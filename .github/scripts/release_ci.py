import sys

sys.dont_write_bytecode = True

import argparse
import hashlib
import json
import os
import re
import subprocess
import uuid
from pathlib import Path

from release_source import BASE_VERSION

os.environ["PYTHONDONTWRITEBYTECODE"] = "1"
ROOT = Path(__file__).resolve().parents[2]
CI = ROOT / "build" / "ci"
PLAN = CI / "plan"
STABLE_TAG = re.compile(rf"v({BASE_VERSION})")
BETA_TAG = re.compile(rf"v({BASE_VERSION})-beta\.([1-9][0-9]*)")
KEEP_BETA_RELEASES = 3
MAX_BETA_NOTE_COMMITS = 50


def run(*args, stdin=None):
    return subprocess.run(
        args, input=stdin, text=True, encoding="utf-8", check=True,
        stdout=subprocess.PIPE, cwd=ROOT,
    ).stdout


def api(endpoint, payload=None):
    if payload is None:
        return json.loads(run("gh", "api", endpoint))
    return json.loads(run(
        "gh", "api", "--method", "POST", endpoint, "--input", "-",
        stdin=json.dumps(payload),
    ))


def pages(endpoint):
    return json.loads(run("gh", "api", "--paginate", "--slurp", endpoint))


def update_release(repository, release_id, payload):
    return json.loads(run(
        "gh", "api", "--method", "PATCH",
        f"repos/{repository}/releases/{release_id}", "--input", "-",
        stdin=json.dumps(payload),
    ))


def parse_version_tuple(version):
    return tuple(int(part) for part in version.split("."))


def remote_state(repository):
    tags = {
        item["name"]: item["commit"]["sha"]
        for page in pages(f"repos/{repository}/tags?per_page=100")
        for item in page
    }
    releases = {}
    all_releases = []
    for page in pages(f"repos/{repository}/releases?per_page=100"):
        for item in page:
            all_releases.append(item)
            tag_name = item.get("tag_name")
            if not tag_name:
                continue
            previous = releases.get(tag_name)
            # 同名标签同时存在草稿与已发布记录时，优先保留已发布 Release。
            if previous is None or (previous.get("draft") and not item.get("draft")):
                releases[tag_name] = item
    return tags, releases, all_releases


def output(**values):
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as stream:
        for key, value in values.items():
            text = str(value)
            if "\n" in text or "\r" in text:
                raise ValueError(f"Expected a single-line output: {key}")
            stream.write(f"{key}={text}\n")


def print_text(text):
    token = uuid.uuid4().hex
    print(f"::stop-commands::{token}", flush=True)
    print(text, flush=True)
    print(f"::{token}::", flush=True)


def read_source():
    source = json.loads((CI / "source.json").read_text(encoding="utf-8"))
    for key in ("app_name", "artifact_name", "version"):
        value = source[key]
        if not isinstance(value, str) or not value.strip() or any(c in value for c in "\r\n"):
            raise ValueError(f"Expected a nonempty single-line metadata value: {key}")
    if re.fullmatch(BASE_VERSION, source["version"]) is None:
        raise ValueError("Expected the application base version in major.minor.patch format.")
    if re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._-]*", source["artifact_name"]) is None:
        raise ValueError("Expected an artifact name using ASCII letters, digits, dots, hyphens or underscores.")
    return source


def read_matrix():
    matrix = json.loads(os.environ["RELEASE_MATRIX"])
    targets = [item["target"] for item in matrix["include"]]
    if not targets or len(targets) != len(set(targets)):
        raise ValueError("Expected a nonempty matrix with unique target identifiers.")
    for target in targets:
        if re.fullmatch(r"[a-z][a-z0-9-]*", target) is None:
            raise ValueError(f"Invalid matrix target: {target}")
    return matrix


def release_notes(mode, version):
    text = (ROOT / ".github" / "CHANGELOG.md").read_text(encoding="utf-8")
    if mode == "current":
        result = text.strip()
    else:
        sections = []
        current = None
        fence = None
        for line in text.splitlines():
            marker = re.match(r"^\s{0,3}(`{3,}|~{3,})", line)
            if marker:
                value = marker.group(1)
                if fence is None:
                    fence = value
                elif value[0] == fence[0] and len(value) >= len(fence):
                    fence = None
            heading = re.match(r"^##\s+(.+?)\s*$", line) if fence is None else None
            if heading:
                title = re.sub(r"\s+#+$", "", heading.group(1))
                pattern = rf"(?:\[v?{re.escape(version)}\]|v?{re.escape(version)})(?:\s+[-—]\s+.+)?"
                current = [] if re.fullmatch(pattern, title) else None
                if current is not None:
                    sections.append(current)
            elif current is not None:
                current.append(line)
        if len(sections) != 1:
            raise ValueError(f"Expected one changelog section for {version}; found {len(sections)}.")
        result = "\n".join(sections[0]).strip()
    if not result:
        raise ValueError("Expected release notes with a nonempty body.")
    return result + "\n"


def previous_release_tag(sha):
    # 基于 Git 历史查找当前提交之前最近的版本标签，不受 Webhook 提交数量截断影响。
    proc = subprocess.run(
        ["git", "describe", "--tags", "--abbrev=0", "--match", "v[0-9]*", f"{sha}^"],
        cwd=ROOT, text=True, encoding="utf-8",
        stdout=subprocess.PIPE, stderr=subprocess.PIPE,
    )
    if proc.returncode != 0:
        return None
    tag = proc.stdout.strip()
    if not (STABLE_TAG.fullmatch(tag) or BETA_TAG.fullmatch(tag)):
        return None
    return tag


def beta_notes(repository, sha):
    prev_tag = previous_release_tag(sha)
    if prev_tag:
        raw = run("git", "log", "--first-parent", "--reverse", "--format=%H%x1f%s", f"{prev_tag}..{sha}")
        entries = [line.split("\x1f", 1) for line in raw.splitlines() if "\x1f" in line]
        if entries:
            shown = entries[-MAX_BETA_NOTE_COMMITS:]
            omitted = len(entries) - len(shown)
            lines = [
                f"- [`{commit_sha[:7]}`](https://github.com/{repository}/commit/{commit_sha}) {subject[:256]}"
                for commit_sha, subject in shown
            ]
            if omitted > 0:
                lines.insert(0, f"- … 已省略更早的 {omitted} 条提交")
            compare_url = f"https://github.com/{repository}/compare/{prev_tag}...{sha[:12]}"
            return "\n".join(lines) + f"\n\n[查看完整变更 ({prev_tag}...{sha[:7]})]({compare_url})\n"

    subject = run("git", "show", "-s", "--format=%s", sha).strip()[:256]
    return f"- [`{sha[:7]}`](https://github.com/{repository}/commit/{sha}) {subject}\n"


def is_stable_released(base_version, tags, releases):
    tag = f"v{base_version}"
    stable = releases.get(tag)
    if stable and not stable.get("draft") and not stable.get("prerelease"):
        return True
    # 正式版标签已存在但 Release 尚未公开时，同样切入下一补丁 Beta，避免版本倒挂。
    return tag in tags


def beta_tag(base_version, sha, tags, releases):
    if is_stable_released(base_version, tags, releases):
        series, patch = base_version.rsplit(".", 1)
        base_version = f"{series}.{int(patch) + 1}"

    matching_sha_numbers = []
    last_number = 0
    for tag in tags.keys() | releases.keys():
        match = BETA_TAG.fullmatch(tag)
        if not match or match[1] != base_version:
            continue
        number = int(match[2])
        last_number = max(last_number, number)
        if tags.get(tag) == sha:
            matching_sha_numbers.append(number)
    number = max(matching_sha_numbers, default=last_number + 1)
    return f"v{base_version}-beta.{number}"


def latest_stable_version(all_releases, publishing_tag=None):
    stable_versions = []
    for rel in all_releases:
        if rel.get("draft") or rel.get("prerelease"):
            continue
        tag = rel.get("tag_name") or ""
        match = STABLE_TAG.fullmatch(tag)
        if match:
            stable_versions.append(parse_version_tuple(match[1]))
    if publishing_tag:
        match = STABLE_TAG.fullmatch(publishing_tag)
        if match:
            stable_versions.append(parse_version_tuple(match[1]))
    return max(stable_versions, default=None)


def select_obsolete_betas(all_releases, current_tag=None, current_channel=None, keep_count=KEEP_BETA_RELEASES):
    latest_stable = latest_stable_version(all_releases, current_tag if current_channel == "release" else None)
    by_series = {}
    obsolete = []
    for rel in all_releases:
        if rel.get("draft") or not rel.get("prerelease"):
            continue
        tag = rel.get("tag_name") or ""
        if tag == current_tag:
            continue
        match = BETA_TAG.fullmatch(tag)
        if not match:
            continue
        base_tuple = parse_version_tuple(match[1])
        beta_num = int(match[2])
        if latest_stable is not None and base_tuple <= latest_stable:
            obsolete.append((rel["id"], tag))
        else:
            by_series.setdefault(base_tuple, []).append((beta_num, rel["id"], tag))

    for base_tuple, items in by_series.items():
        limit = keep_count
        if current_channel == "beta" and current_tag:
            cur_match = BETA_TAG.fullmatch(current_tag)
            if cur_match and parse_version_tuple(cur_match[1]) == base_tuple:
                limit = max(0, keep_count - 1)
        items.sort(key=lambda entry: (entry[0], entry[1]), reverse=True)
        for _, release_id, tag in items[limit:]:
            obsolete.append((release_id, tag))
    return obsolete


def cleanup_old_betas(
    repository, tags, all_releases, current_tag=None, current_channel=None,
    keep_count=KEEP_BETA_RELEASES, dry_run=False,
):
    obsolete = select_obsolete_betas(
        all_releases, current_tag=current_tag, current_channel=current_channel, keep_count=keep_count,
    )
    if not obsolete:
        print("No obsolete beta releases to clean up.")
        return

    obsolete_ids = {release_id for release_id, _ in obsolete}
    remaining_tags = {
        rel.get("tag_name")
        for rel in all_releases
        if rel.get("id") not in obsolete_ids and rel.get("tag_name")
    }
    if current_tag:
        remaining_tags.add(current_tag)

    for release_id, tag in obsolete:
        if dry_run:
            tag_action = " + tag" if tag in tags and tag not in remaining_tags else ""
            print(f"[dry-run] Would delete obsolete beta release{tag_action}: {tag} (id={release_id})")
            continue
        try:
            run("gh", "api", "--method", "DELETE", f"repos/{repository}/releases/{release_id}")
            print(f"Deleted obsolete beta release: {tag} (id={release_id})")
        except subprocess.CalledProcessError as error:
            print(f"::warning::Failed to delete obsolete beta release {tag} (id={release_id}): exit {error.returncode}")
            continue
        if tag in tags and tag not in remaining_tags:
            try:
                run("gh", "api", "--method", "DELETE", f"repos/{repository}/git/refs/tags/{tag}")
                print(f"Deleted obsolete beta tag: {tag}")
            except subprocess.CalledProcessError as error:
                print(f"::warning::Failed to delete obsolete beta tag {tag}: exit {error.returncode}")


def check_tag(tags, releases, plan):
    if plan["channel"] == "release":
        ref = f"refs/tags/{plan['tag']}"
        if os.environ["GITHUB_EVENT_NAME"] != "push" or os.environ["GITHUB_REF"] != ref:
            raise ValueError(f"Publishing this application version requires a push of {ref}.")
        if plan["tag"] not in tags:
            raise ValueError(f"The pushed release tag no longer exists: {ref}.")
        release = releases.get(plan["tag"])
        if not release or release["draft"]:
            latest = latest_stable_version(releases.values())
            if latest is not None and parse_version_tuple(plan["version"]) <= latest:
                raise ValueError("The new release must be newer than the latest published stable version.")

    tag_sha = tags.get(plan["tag"])
    if tag_sha is not None and tag_sha != plan["sha"]:
        raise ValueError(f"Tag {plan['tag']} points to {tag_sha}; expected {plan['sha']}.")


def release_commit():
    return run("git", "rev-parse", f"{os.environ['GITHUB_SHA']}^{{commit}}").strip()


def prepare(args):
    source = read_source()
    repository = os.environ["GITHUB_REPOSITORY"]
    run_id = os.environ["GITHUB_RUN_ID"]
    sha = release_commit()
    version_code = int(run("git", "rev-list", "--count", sha))
    matrix = read_matrix()
    notes = (
        beta_notes(repository, sha) if args.channel == "beta"
        else release_notes(args.changelog_mode, source["version"])
    )
    tags, releases, _ = (
        remote_state(repository) if args.channel == "beta" or not args.build_only else ({}, {}, [])
    )
    tag = f"v{source['version']}"
    if args.channel == "beta":
        tag = beta_tag(source["version"], sha, tags, releases)
    plan = {
        "repository": repository, "run_id": run_id, "sha": sha,
        "channel": args.channel, "app_name": source["app_name"],
        "artifact_name": source["artifact_name"], "base_version": source["version"],
        "version": tag.removeprefix("v"), "version_code": version_code, "tag": tag,
        "matrix": matrix, "publish_release": not args.build_only,
    }
    PLAN.mkdir(parents=True, exist_ok=True)
    (PLAN / "release.json").write_text(json.dumps(plan, indent=2) + "\n", encoding="utf-8")
    (PLAN / "notes.md").write_text(notes, encoding="utf-8")

    if plan["publish_release"]:
        check_tag(tags, releases, plan)
    summary = (
        f"App: {plan['app_name']}\nMode: {'release' if plan['publish_release'] else 'build only'}\n"
        f"Base version: {plan['base_version']}\n"
        f"Version: {plan['version']}\nPlanned tag: {plan['tag']}\nCommit: {plan['sha']}\n\n{notes}"
    )
    print_text(summary)
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as stream:
        stream.write(summary)
    existing = releases.get(plan["tag"]) if plan["publish_release"] else None
    if existing and not existing["draft"]:
        if tags.get(plan["tag"]) != plan["sha"]:
            raise ValueError("Expected the published tag to resolve to the planned commit.")
        print(f"Release already published: {existing['html_url']}")
        output(should_build="false")
        return
    output(
        should_build="true", publish_release=str(plan["publish_release"]).lower(),
        app_name=plan["app_name"], version=plan["version"],
        tag=plan["tag"], matrix=json.dumps(matrix, separators=(",", ":")),
    )


def load_plan():
    plan = json.loads((PLAN / "release.json").read_text(encoding="utf-8"))
    if plan["sha"] != release_commit():
        raise ValueError("Expected the release plan to match the triggering commit.")
    for key, env in (("repository", "GITHUB_REPOSITORY"), ("run_id", "GITHUB_RUN_ID")):
        if plan[key] != os.environ[env]:
            raise ValueError(f"Expected the release plan to match {env}.")
    return plan


def package_files(directory, target, plan):
    if target not in {item["target"] for item in plan["matrix"]["include"]}:
        raise ValueError(f"Expected a planned build target: {target}")
    prefix = f"{plan['artifact_name']}-v{plan['version']}-{target}"
    expected = {prefix + suffix for suffix in (".apk", ".apk.json", ".sha256", ".manifest.json")}
    files = sorted(directory.iterdir())
    if {path.name for path in files} != expected:
        raise ValueError(f"Release package list differs from the expected files for {target}.")
    for path in files:
        if path.is_symlink() or not path.is_file() or path.stat().st_size == 0:
            raise ValueError(f"Expected a nonempty packaged file: {path.name}")
    manifest = json.loads((directory / f"{prefix}.manifest.json").read_text(encoding="utf-8"))
    if (manifest["sha"], manifest["version"], manifest["target"]) != (plan["sha"], plan["version"], target):
        raise ValueError("Package manifest differs from the release plan.")
    if set(manifest["files"]) != expected - {f"{prefix}.manifest.json"}:
        raise ValueError("Package manifest does not identify the complete release file list.")
    for name, metadata in manifest["files"].items():
        path = directory / name
        with path.open("rb") as stream:
            digest = hashlib.file_digest(stream, "sha256").hexdigest()
        if path.stat().st_size != metadata["bytes"] or digest != metadata["sha256"]:
            raise ValueError(f"Package size or digest differs from its manifest: {name}")
    report = json.loads((directory / f"{prefix}.apk.json").read_text(encoding="utf-8"))
    expected_apk = (f"{prefix}.apk", plan["version"], plan["version_code"])
    if (report["apk"], report["versionName"], report["versionCode"]) != expected_apk:
        raise ValueError("APK report differs from the release package and planned version.")
    if report["sha256"] != manifest["files"][f"{prefix}.apk"]["sha256"]:
        raise ValueError("APK report digest differs from its package manifest.")
    return files


def collect_packages(plan):
    targets = [item["target"] for item in plan["matrix"]["include"]]
    directory = CI / "artifacts"
    prefix = f"packages-{plan['channel']}-"
    expected = {f"{prefix}{target}" for target in targets}
    actual = {path.name for path in directory.iterdir()}
    # download-artifact 只匹配到一个产物时直接解包到目标目录。
    if len(targets) == 1 and expected.isdisjoint(actual):
        return package_files(directory, targets[0], plan)
    if actual != expected:
        raise ValueError(f"Expected matrix artifacts {sorted(expected)}; found {sorted(actual)}.")
    files = [path for target in targets for path in package_files(directory / f"{prefix}{target}", target, plan)]
    if len({path.name for path in files}) != len(files):
        raise ValueError("Expected unique release asset filenames across all targets.")
    return files


def publish(_args):
    plan = load_plan()
    if not plan["publish_release"]:
        raise ValueError("A build-only plan cannot create tags or publish a Release.")
    files = collect_packages(plan)
    repository = plan["repository"]
    tags, releases, all_releases = remote_state(repository)
    if plan["channel"] == "beta":
        match = BETA_TAG.fullmatch(plan["tag"])
        if not match:
            raise ValueError("Expected a vX.Y.Z-beta.N tag in the Beta release plan.")
        planned_base = match[1]
        latest = latest_stable_version(all_releases)
        if f"v{planned_base}" in tags or (latest is not None and parse_version_tuple(planned_base) <= latest):
            print(f"Skipping obsolete beta {plan['tag']}: a stable version already covers it.")
            return
    check_tag(tags, releases, plan)
    release = releases.get(plan["tag"])
    if release and not release["draft"]:
        if tags.get(plan["tag"]) != plan["sha"]:
            raise ValueError("Expected the published tag to resolve to the planned commit.")
        print(f"Release already published: {release['html_url']}")
        return

    if plan["tag"] not in tags:
        api(f"repos/{repository}/git/refs", {"ref": f"refs/tags/{plan['tag']}", "sha": plan["sha"]})
    metadata = {
        "tag_name": plan["tag"], "target_commitish": plan["sha"],
        "name": f"{plan['app_name']} v{plan['version']}",
        "body": (PLAN / "notes.md").read_text(encoding="utf-8"),
        "draft": True, "prerelease": plan["channel"] == "beta",
    }
    if release:
        release = update_release(repository, release["id"], metadata)
    else:
        release = api(f"repos/{repository}/releases", metadata)
    run("gh", "release", "upload", plan["tag"], *map(str, files), "--repo", repository, "--clobber")
    assets = [
        item for page in pages(f"repos/{repository}/releases/{release['id']}/assets?per_page=100")
        for item in page
    ]
    expected = {path.name: path.stat().st_size for path in files}
    actual = {item["name"]: item["size"] for item in assets if item["state"] == "uploaded"}
    if actual != expected or len(assets) != len(files):
        raise ValueError("Draft assets differ from the complete matrix package list.")
    paths = {path.name: path for path in files}
    for asset in assets:
        digest = asset.get("digest")
        if digest:
            with paths[asset["name"]].open("rb") as stream:
                expected_digest = "sha256:" + hashlib.file_digest(stream, "sha256").hexdigest()
            if digest != expected_digest:
                raise ValueError(f"Asset digest mismatch: {asset['name']}")
    release = update_release(repository, release["id"], {
        "draft": False, "prerelease": plan["channel"] == "beta",
        "make_latest": "true" if plan["channel"] == "release" else "false",
    })
    print(f"Published release: {release['html_url']}")
    cleanup_old_betas(
        repository, tags, all_releases,
        current_tag=plan["tag"], current_channel=plan["channel"],
    )


def cleanup_command(args):
    if args.keep_betas < 1:
        raise ValueError("Expected --keep-betas to be at least 1.")
    repository = args.repository or os.environ["GITHUB_REPOSITORY"]
    tags, _, all_releases = remote_state(repository)
    cleanup_old_betas(
        repository, tags, all_releases,
        keep_count=args.keep_betas, dry_run=args.dry_run,
    )


def main():
    parser = argparse.ArgumentParser(description="Prepare, verify and publish matrix releases.")
    commands = parser.add_subparsers(dest="command")
    prepare_parser = commands.add_parser("prepare", help="Check metadata and save the release plan.")
    prepare_parser.add_argument("--channel", choices=("release", "beta"), required=True)
    prepare_parser.add_argument("--changelog-mode", choices=("current", "versioned"), default="versioned")
    prepare_parser.add_argument("--build-only", action="store_true", help="Build the selected channel without publishing.")
    prepare_parser.set_defaults(action=prepare)
    publish_parser = commands.add_parser("publish", help="Publish the complete release through a draft.")
    publish_parser.set_defaults(action=publish)
    cleanup_parser = commands.add_parser("cleanup", help="Delete superseded or excess beta releases and tags.")
    cleanup_parser.add_argument("--repository", help="GitHub repository in owner/name format.")
    cleanup_parser.add_argument("--keep-betas", type=int, default=KEEP_BETA_RELEASES)
    cleanup_parser.add_argument("--dry-run", action="store_true")
    cleanup_parser.set_defaults(action=cleanup_command)
    args = parser.parse_args()
    if args.command is None:
        parser.print_help()
        return 0
    try:
        args.action(args)
    except (KeyError, ValueError, OSError, subprocess.CalledProcessError) as error:
        print(f"Release operation failed: {type(error).__name__}", file=sys.stderr)
        if isinstance(error, (KeyError, ValueError)):
            print(str(error), file=sys.stderr)
        elif isinstance(error, OSError):
            print(f"errno={error.errno}; filename={error.filename}", file=sys.stderr)
        else:
            print(f"Command exited with status {error.returncode}.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
