package com.example.c001apk.compose.ui.main

import android.content.Context
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.CookieUtil.openInBrowser
import com.example.c001apk.compose.util.CoolapkLink
import com.example.c001apk.compose.util.CoolapkLinkTarget
import com.example.c001apk.compose.util.makeToast
import com.example.c001apk.compose.util.openInBrowser

fun AppNavigator.onOpenLink(
    context: Context,
    url: String,
    title: String? = null,
    onSearch: ((String) -> Unit)? = null,
    onViewFeed: ((String, Boolean, String?) -> Unit)? = null,
) {
    when (val target = CoolapkLink.resolve(url, title)) {
        is CoolapkLinkTarget.Feed -> {
            if (onViewFeed != null) onViewFeed(target.id, target.openReplies, target.replyId)
            else navigateToFeed(target.id, target.openReplies, target.replyId)
        }

        is CoolapkLinkTarget.Event -> navigateToEvent(target.id)
        is CoolapkLinkTarget.User -> navigateToUser(target.uid)
        CoolapkLinkTarget.UserFollowList ->
            navigateToFFFList(CookieUtil.uid, FFFListType.USER_FOLLOW.name, null, null)

        is CoolapkLinkTarget.CoolPic -> navigateToCoolPic(target.tag)
        is CoolapkLinkTarget.Topic -> navigateToTopic(tag = target.tag, id = target.id)
        is CoolapkLinkTarget.App -> navigateToApp(target.packageName)
        is CoolapkLinkTarget.Carousel -> navigateToCarousel(target.url, target.title)
        is CoolapkLinkTarget.Dyh -> navigateToDyh(target.id, target.title)
        is CoolapkLinkTarget.Collection -> navigateToCollection(target.id)
        is CoolapkLinkTarget.Search -> {
            if (target.keyword.isBlank()) navigateToSearch(null, null, null)
            else {
                onSearch?.invoke(target.keyword)
                navigateToSearchResult(target.keyword, null, null, null)
            }
        }

        is CoolapkLinkTarget.ExternalWeb -> {
            if (openInBrowser) context.openInBrowser(target.url) else navigateToWebView(target.url)
        }

        is CoolapkLinkTarget.ExternalApp -> context.openInBrowser(target.url)
        CoolapkLinkTarget.Unsupported ->
            context.makeToast(context.getString(R.string.link_unsupported))
    }
}


fun AppNavigator.navigateToCopyText(text: String?) = navigate(AppDestination.CopyText(text))
fun AppNavigator.navigateToFeed(
    id: String,
    isViewReply: Boolean = false,
    replyId: String? = null,
) = navigate(AppDestination.Feed(id, isViewReply || !replyId.isNullOrBlank(), replyId))
fun AppNavigator.navigateToUser(uid: String) = navigate(AppDestination.User(uid))
fun AppNavigator.navigateToTopic(tag: String?, id: String?) = navigate(AppDestination.Topic(tag, id))
fun AppNavigator.navigateToWebView(url: String, isLogin: Boolean = false) =
    navigate(AppDestination.WebView(url, isLogin))
fun AppNavigator.navigateToSearch(title: String?, pageType: String?, pageParam: String?) =
    navigate(AppDestination.Search(title, pageType, pageParam))
fun AppNavigator.navigateToSearchResult(
    keyword: String,
    title: String?,
    pageType: String?,
    pageParam: String?,
    initialTab: Int = 0,
) = navigate(AppDestination.SearchResult(keyword, title, pageType, pageParam, initialTab))
fun AppNavigator.navigateToApp(packageName: String) = navigate(AppDestination.App(packageName))
fun AppNavigator.navigateToCarousel(url: String, title: String) = navigate(AppDestination.Carousel(url, title))
fun AppNavigator.navigateToEvent(id: String) = navigate(AppDestination.Event(id))
fun AppNavigator.navigateToFFFList(uid: String?, type: String, id: String?, title: String?) =
    navigate(AppDestination.FFFList(uid, type, id, title))
fun AppNavigator.navigateToDyh(id: String, title: String) = navigate(AppDestination.Dyh(id, title))
fun AppNavigator.navigateToCoolPic(title: String) = navigate(AppDestination.CoolPic(title))
fun AppNavigator.navigateToNotice(type: String) = navigate(AppDestination.Notice(type))
fun AppNavigator.navigateToBlackList(type: String) = navigate(AppDestination.BlackList(type))
fun AppNavigator.navigateToHistory(type: String) = navigate(AppDestination.History(type))
fun AppNavigator.navigateToChat(ukey: String, uid: String, username: String) =
    navigate(AppDestination.Chat(ukey, uid, username))
fun AppNavigator.navigateToCollection(id: String) = navigate(AppDestination.Collection(id))
