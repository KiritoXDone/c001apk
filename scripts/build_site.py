#!/usr/bin/env python3
"""Assemble and pre-render the static c001apk website for GitHub Pages."""

import sys

sys.dont_write_bytecode = True

import argparse
import html
import json
import os
import re
import shutil
import subprocess
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

ROOT = Path(__file__).resolve().parents[1]
SITE_SRC = ROOT / "site"
CHANGELOG_SRC = ROOT / ".github" / "CHANGELOG.md"
DEFAULT_REPO = "KiritoXDone/c001apk"
DEFAULT_SITE_URL = "https://kiritoxdone.github.io/c001apk"
FIRST_PAGE = 3
ENTRY_LIMIT = 5

PAGES = (
    {
        "lang": "zh",
        "locale": "zh-CN",
        "og_locale": "zh_CN",
        "path": "",
        "toggle": "?lang=zh",
    },
    {
        "lang": "en",
        "locale": "en",
        "og_locale": "en_US",
        "path": "en/",
        "toggle": "en/",
    },
)


def load_strings(site_dir: Path) -> Dict[str, Dict[str, str]]:
    raw = (site_dir / "assets" / "strings.js").read_text(encoding="utf-8").strip()
    prefix = "globalThis.C001apkStrings ="
    if not raw.startswith(prefix):
        raise ValueError("site/assets/strings.js must start with 'globalThis.C001apkStrings ='")
    payload = raw[len(prefix) :].strip()
    if payload.endswith(";"):
        payload = payload[:-1].strip()
    return json.loads(payload)


def translate(strings: Dict[str, Dict[str, str]], lang: str, key: str, params: Optional[Dict[str, Any]] = None) -> str:
    value = strings.get(lang, {}).get(key) or strings.get("zh", {}).get(key) or key
    if params:
        for name, replacement in params.items():
            value = value.replace("{" + name + "}", str(replacement))
    return value


def parse_changelog(markdown: str) -> List[Dict[str, Any]]:
    versions: List[Dict[str, Any]] = []
    current: Optional[Dict[str, Any]] = None
    last_entry: Optional[Dict[str, str]] = None
    head_re = re.compile(
        r"^##\s+v?(\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?)\s*(?:[—–-]\s*(\d{4}-\d{2}-\d{2})|\((\d{4}-\d{2}-\d{2})\))?\s*$"
    )
    item_re = re.compile(r"^[-*]\s+(.+)$")
    for raw in markdown.splitlines():
        line = raw.rstrip()
        head = head_re.match(line)
        if head:
            version = head.group(1)
            current = {
                "tag": f"v{version}",
                "version": version,
                "date": head.group(2) or head.group(3) or "",
                "entries": [],
            }
            versions.append(current)
            last_entry = None
            continue
        if current is None:
            continue
        item = item_re.match(line)
        if item:
            last_entry = {"text": item.group(1).strip()}
            current["entries"].append(last_entry)
            continue
        if last_entry is not None and re.match(r"^\s+\S", raw):
            last_entry["text"] += f" {raw.strip()}"
    return versions


def format_date(iso: str, lang: str) -> str:
    if not iso:
        return ""
    try:
        dt = datetime.strptime(iso, "%Y-%m-%d").replace(tzinfo=timezone.utc)
    except ValueError:
        return iso
    if lang == "zh":
        return f"{dt.year}年{dt.month}月{dt.day}日"
    months = (
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )
    return f"{months[dt.month - 1]} {dt.day}, {dt.year}"


def format_compact_number(count: int, lang: str) -> str:
    if lang == "zh":
        if count >= 10000:
            return f"{count / 10000:.1f}万".replace(".0万", "万")
        return str(count)
    if count >= 1000:
        return f"{count / 1000:.1f}k".replace(".0k", "k")
    return str(count)


def format_entry_html(text: str, repo_url: str) -> str:
    parts = re.split(r"(`[^`]+`|#\d+)", text)
    out: List[str] = []
    for part in parts:
        if len(part) > 2 and part.startswith("`") and part.endswith("`"):
            out.append(f"<code>{html.escape(part[1:-1], quote=True)}</code>")
        elif re.fullmatch(r"#\d+", part):
            num = part[1:]
            out.append(f'<a class="pr-link" href="{repo_url}/issues/{num}">{html.escape(part, quote=True)}</a>')
        else:
            out.append(html.escape(part, quote=True))
    return "".join(out)


def render_timeline_html(
    versions: List[Dict[str, Any]],
    strings: Dict[str, Dict[str, str]],
    lang: str,
    repo_url: str,
) -> str:
    latest_tag = versions[0]["tag"] if versions else ""
    chunks: List[str] = []
    for version in versions[:FIRST_PAGE]:
        tag = html.escape(version["tag"], quote=True)
        ver_text = html.escape(version["version"], quote=True)
        held = 0
        rows: List[str] = []
        for idx, entry in enumerate(version["entries"]):
            extra = idx >= ENTRY_LIMIT
            if extra:
                held += 1
            cls = "entry extra" if extra else "entry"
            rows.append(f'<li class="{cls}"><span class="entry-text">{format_entry_html(entry["text"], repo_url)}</span></li>')
        latest_badge = (
            f'<span class="latest">{html.escape(translate(strings, lang, "clLatest"), quote=True)}</span>'
            if version["tag"] == latest_tag
            else ""
        )
        date_html = (
            f'<time datetime="{version["date"]}">{html.escape(format_date(version["date"], lang), quote=True)}</time>'
            if version["date"]
            else ""
        )
        gh_label = html.escape(translate(strings, lang, "clOnGithubLabel", {"version": version["version"]}), quote=True)
        gh_text = html.escape(translate(strings, lang, "clOnGithub"), quote=True)
        expand_html = (
            f'<button class="expand" type="button" data-expand>'
            f'{html.escape(translate(strings, lang, "clExpand", {"count": held}), quote=True)}</button>'
            if held
            else ""
        )
        chunks.append(
            f'<article class="release" id="{tag}">'
            f'<header class="release-head">'
            f'<h3 class="ver-row"><a class="ver" href="#{tag}">{ver_text}</a>{latest_badge}</h3>'
            f'<p class="when">{date_html}<a href="{repo_url}/releases/tag/{tag}" aria-label="{gh_label}">{gh_text}</a></p>'
            f"</header>"
            f'<div class="release-body"><ul class="entries">{"".join(rows)}</ul>{expand_html}</div>'
            f"</article>"
        )
    return "\n".join(chunks)


def github_get_json(endpoint: str) -> Optional[Any]:
    gh = shutil.which("gh")
    if gh:
        proc = subprocess.run([gh, "api", endpoint], capture_output=True, text=True, check=False)
        if proc.returncode == 0 and proc.stdout.strip():
            try:
                return json.loads(proc.stdout)
            except json.JSONDecodeError:
                pass
    url = f"https://api.github.com/{endpoint.lstrip('/')}"
    headers = {"Accept": "application/vnd.github+json", "User-Agent": "c001apk-site-builder"}
    token = os.environ.get("GH_TOKEN") or os.environ.get("GITHUB_TOKEN")
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except (urllib.error.URLError, TimeoutError, json.JSONDecodeError):
        return None


def fetch_text(url: str) -> Optional[str]:
    headers = {"User-Agent": "c001apk-site-builder"}
    token = os.environ.get("GH_TOKEN") or os.environ.get("GITHUB_TOKEN")
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=12) as resp:
            return resp.read().decode("utf-8")
    except (urllib.error.URLError, TimeoutError, UnicodeDecodeError):
        return None


def pack_release(raw: Dict[str, Any]) -> Dict[str, Any]:
    assets = []
    sha_by_name: Dict[str, str] = {}
    for asset in raw.get("assets") or []:
        name = asset.get("name", "")
        if name.endswith(".sha256") and asset.get("browser_download_url"):
            text = fetch_text(asset["browser_download_url"])
            if text:
                parts = text.strip().split()
                if len(parts) >= 2 and re.fullmatch(r"[0-9a-fA-F]{64}", parts[0]):
                    sha_by_name[parts[-1].lstrip("*")] = f"sha256:{parts[0].lower()}"
    for asset in raw.get("assets") or []:
        name = asset.get("name", "")
        digest = asset.get("digest") or sha_by_name.get(name)
        assets.append({"name": name, "size": asset.get("size"), "digest": digest})
    return {
        "tag": raw.get("tag_name", ""),
        "publishedAt": raw.get("published_at", ""),
        "prerelease": bool(raw.get("prerelease", False)),
        "assets": assets,
    }


def fetch_release_metadata(repo: str) -> Optional[Dict[str, Any]]:
    repo_info = github_get_json(f"repos/{repo}")
    releases = github_get_json(f"repos/{repo}/releases?per_page=15")
    if not isinstance(releases, list):
        return None
    stable = next((r for r in releases if not r.get("draft") and not r.get("prerelease")), None)
    beta = next((r for r in releases if not r.get("draft") and r.get("prerelease")), None)
    if stable is None and beta is None:
        return None
    stars = repo_info.get("stargazers_count") if isinstance(repo_info, dict) else None
    return {
        "stars": stars,
        "stable": pack_release(stable) if stable else None,
        "beta": pack_release(beta) if beta else None,
    }


def replace_once(content: str, pattern: str, replacement: str) -> str:
    updated, count = re.subn(pattern, lambda _m: replacement, content, count=1, flags=re.DOTALL)
    if count != 1:
        raise ValueError(f"Expected 1 match for pattern {pattern!r}, found {count}")
    return updated


def render_page(
    template: str,
    page: Dict[str, str],
    strings: Dict[str, Dict[str, str]],
    versions: List[Dict[str, Any]],
    release_meta: Optional[Dict[str, Any]],
    site_url: str,
    repo_url: str,
) -> str:
    lang = page["lang"]
    up = "../" * (len(page["path"].split("/")) - 1)

    def plain(key: str, params: Optional[Dict[str, Any]] = None) -> str:
        return html.escape(translate(strings, lang, key, params).replace("|", ""), quote=True)

    def breakable(key: str, params: Optional[Dict[str, Any]] = None) -> str:
        return html.escape(translate(strings, lang, key, params), quote=True).replace("|", "<wbr>")

    stable = (release_meta or {}).get("stable")
    if stable and stable.get("tag"):
        latest_ver = stable["tag"].lstrip("v")
        latest_date = (stable.get("publishedAt") or "")[:10]
    elif versions:
        latest_ver = versions[0]["version"]
        latest_date = versions[0]["date"]
    else:
        latest_ver = ""
        latest_date = ""

    ld_json: Dict[str, Any] = {
        "@context": "https://schema.org",
        "@type": "SoftwareApplication",
        "name": "c001apk",
        "url": site_url + page["path"],
        "description": translate(strings, lang, "pageDescription"),
        "inLanguage": page["locale"],
        "applicationCategory": "SocialNetworkingApplication",
        "operatingSystem": "Android 7.0+",
        "image": f"{site_url}preview.png",
        "downloadUrl": f"{repo_url}/releases/latest",
        "license": "https://www.gnu.org/licenses/agpl-3.0.html",
        "isAccessibleForFree": True,
        "offers": {"@type": "Offer", "price": "0", "priceCurrency": "USD"},
        "sameAs": [repo_url],
    }
    if latest_ver:
        ld_json["softwareVersion"] = latest_ver
    if latest_date:
        ld_json["dateModified"] = latest_date

    alternates = "\n".join(
        f'  <link rel="alternate" hreflang="{p["locale"]}" href="{site_url}{p["path"]}">'
        for p in PAGES
    )
    ld_serialized = json.dumps(ld_json, ensure_ascii=False).replace("<", "\\u003c")
    seo_head = "\n".join(
        [
            f'  <link rel="canonical" href="{site_url}{page["path"]}">',
            alternates,
            f'  <link rel="alternate" hreflang="x-default" href="{site_url}">',
            f'  <meta property="og:url" content="{site_url}{page["path"]}">',
            f'  <meta property="og:locale" content="{page["og_locale"]}">',
            f'  <script type="application/ld+json">{ld_serialized}</script>',
        ]
    )

    out = template
    out = replace_once(out, r'<html lang="[^"]*"', f'<html lang="{page["locale"]}" data-page-lang="{lang}"')
    out = replace_once(out, r"<title>[^<]*</title>", f"<title>{plain('pageTitle')}</title>")
    out = replace_once(
        out,
        r'<meta name="description" content="[^"]*"',
        f'<meta name="description" content="{plain("pageDescription")}"',
    )
    out = replace_once(
        out,
        r'<meta property="og:description" content="[^"]*"',
        f'<meta property="og:description" content="{plain("heroLede")}"',
    )
    out = replace_once(
        out,
        r'<meta property="og:image" content="[^"]*"',
        f'<meta property="og:image" content="{site_url}preview.png"',
    )
    out = replace_once(
        out,
        r'<meta name="twitter:card" content="summary_large_image">\n',
        f'<meta name="twitter:card" content="summary_large_image">\n{seo_head}\n',
    )

    # Translate static data-i18n elements and placeholders.
    out = re.sub(
        r'(<(\w+)\b[^>]*\bdata-i18n="(\w+)"[^>]*>)[^<]*(</\2>)',
        lambda m: f"{m.group(1)}{breakable(m.group(3))}{m.group(4)}",
        out,
    )
    out = re.sub(
        r'(\bplaceholder=")[^"]*("[^>]*data-i18n-placeholder="(\w+)")',
        lambda m: f"{m.group(1)}{plain(m.group(3))}{m.group(2)}",
        out,
    )

    # Pre-render stars count to prevent layout shift on load.
    stars = (release_meta or {}).get("stars")
    if isinstance(stars, int):
        compact = html.escape(format_compact_number(stars, lang), quote=True)
        out = replace_once(
            out,
            r'<span id="stars" class="stars" hidden></span>',
            f'<span id="stars" class="stars" data-count="{stars}">{compact}</span>',
        )

    if latest_ver:
        out = replace_once(out, r'<p class="get-ver" id="dl-version"></p>', f'<p class="get-ver" id="dl-version">{html.escape(latest_ver)}</p>')
    if latest_date:
        dl_date = plain("dlMeta", {"date": format_date(latest_date, lang)})
        out = replace_once(out, r'<p class="get-date" id="dl-meta"></p>', f'<p class="get-date" id="dl-meta">{dl_date}</p>')

    if versions:
        oldest = next((v for v in reversed(versions) if v["date"]), None)
        if oldest:
            meta_text = plain("clMeta", {"count": len(versions), "date": format_date(oldest["date"], lang)})
            out = replace_once(out, r'<p class="section-sub" id="cl-meta"></p>', f'<p class="section-sub" id="cl-meta">{meta_text}</p>')
        timeline = render_timeline_html(versions, strings, lang, repo_url)
        out = replace_once(
            out,
            r'<div class="timeline" id="timeline"></div>',
            f'<div class="timeline" id="timeline">\n{timeline}\n</div>',
        )

    # Update language switcher links and aria-current.
    lang_links = []
    for p in PAGES:
        href = f"{up}{p['toggle']}"
        current_attr = ' aria-current="page"' if p["lang"] == lang else ""
        label = "中文" if p["lang"] == "zh" else "EN"
        lang_links.append(
            f'<a class="seg" data-lang="{p["lang"]}" href="{href}" hreflang="{p["locale"]}" lang="{p["locale"]}"{current_attr}>{label}</a>'
        )
    out = replace_once(
        out,
        r'<div class="segs small" id="langs"[^>]*>.*?</div>',
        f'<div class="segs small" id="langs" role="group" aria-label="{plain("langGroup")}">{"".join(lang_links)}</div>',
    )

    if up:
        out = re.sub(r'(\b(?:href|src)=")(assets/|favicon\.svg|icon\.png)', rf"\1{up}\2", out)

    return out


def build_site(output_dir: Path, site_url: str, repo: str, offline: bool) -> Tuple[int, Optional[Dict[str, Any]]]:
    normalized_url = site_url.rstrip("/") + "/"
    repo_url = f"https://github.com/{repo}"

    if output_dir.exists():
        shutil.rmtree(output_dir)
    shutil.copytree(SITE_SRC, output_dir)
    shutil.copy2(CHANGELOG_SRC, output_dir / "CHANGELOG.md")
    (output_dir / ".nojekyll").write_text("", encoding="utf-8")

    release_meta = None if offline else fetch_release_metadata(repo)
    if release_meta is not None:
        (output_dir / "release.json").write_text(
            json.dumps(release_meta, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )
    else:
        print("info: building without live GitHub release metadata; falling back to CHANGELOG.md", file=sys.stderr)

    strings = load_strings(output_dir)
    versions = parse_changelog((output_dir / "CHANGELOG.md").read_text(encoding="utf-8"))
    template = (SITE_SRC / "index.html").read_text(encoding="utf-8")

    for page in PAGES:
        rendered = render_page(template, page, strings, versions, release_meta, normalized_url, repo_url)
        dest = output_dir / page["path"] / "index.html"
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(rendered, encoding="utf-8")

    # Provide a clean /zh/ redirect pointing to the canonical Chinese root.
    zh_redirect = output_dir / "zh" / "index.html"
    zh_redirect.parent.mkdir(parents=True, exist_ok=True)
    zh_redirect.write_text(
        "<!doctype html>\n"
        '<html lang="zh-CN"><head><meta charset="utf-8">'
        f'<link rel="canonical" href="{normalized_url}">'
        '<meta http-equiv="refresh" content="0; url=../">'
        "<script>location.replace('../' + location.search + location.hash);</script>"
        "<title>c001apk</title></head><body><a href=\"../\">c001apk</a></body></html>\n",
        encoding="utf-8",
    )

    sitemap_urls = "\n".join(
        f"  <url><loc>{normalized_url}{p['path']}</loc></url>" for p in PAGES
    )
    (output_dir / "sitemap.xml").write_text(
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'
        f"{sitemap_urls}\n"
        "</urlset>\n",
        encoding="utf-8",
    )
    (output_dir / "robots.txt").write_text(
        f"User-agent: *\nAllow: /\nSitemap: {normalized_url}sitemap.xml\n",
        encoding="utf-8",
    )
    return len(versions), release_meta


def main() -> int:
    parser = argparse.ArgumentParser(description="Assemble and pre-render the c001apk static site.")
    parser.add_argument("--output", default=str(ROOT / "build" / "site"), help="Output directory (default: build/site)")
    parser.add_argument("--site-url", default=os.environ.get("SITE_URL", DEFAULT_SITE_URL), help="Canonical site URL")
    parser.add_argument("--repo", default=os.environ.get("SITE_REPOSITORY", DEFAULT_REPO), help="GitHub owner/repo")
    parser.add_argument("--offline", action="store_true", help="Skip GitHub API calls and use local CHANGELOG.md only")
    args = parser.parse_args()

    out = Path(args.output)
    version_count, release_meta = build_site(out, args.site_url, args.repo, args.offline)
    stable_tag = ((release_meta or {}).get("stable") or {}).get("tag") or "fallback"
    beta_tag = ((release_meta or {}).get("beta") or {}).get("tag") or "none"
    print(f"Site assembled in {out} ({version_count} changelog releases, stable={stable_tag}, beta={beta_tag})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
