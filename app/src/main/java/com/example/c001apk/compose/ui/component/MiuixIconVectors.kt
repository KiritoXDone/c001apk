package com.example.c001apk.compose.ui.component

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.AiWriting
import top.yukonga.miuix.kmp.icon.symbol.AppData
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Blocklist
import top.yukonga.miuix.kmp.icon.symbol.Bookmark
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.CloseSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Create
import top.yukonga.miuix.kmp.icon.symbol.Custom
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.EyeProtection
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.HapticIntensity
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HighlighterPen
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.LikeSelected
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.MapAlbum
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MotionPhoto
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Remove2
import top.yukonga.miuix.kmp.icon.symbol.RemoveContact
import top.yukonga.miuix.kmp.icon.symbol.Rename
import top.yukonga.miuix.kmp.icon.symbol.Reply
import top.yukonga.miuix.kmp.icon.symbol.Report
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.RotateLeft
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.ScreenSize
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SharedMembers
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.Slideshow
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.SoundVibration
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.VerticalSplit
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector

// 导航和设置项接收 ImageVector，同一符号只转换一次。
internal object MiuixIconVectors {
    val add by vector { MiuixIcons.Symbol.Add }
    val addCircle by vector { MiuixIcons.Symbol.AddCircle }
    val ai by vector { MiuixIcons.Symbol.Ai }
    val aiWriting by vector { MiuixIcons.Symbol.AiWriting }
    val appData by vector { MiuixIcons.Symbol.AppData }
    val appSettings by vector { MiuixIcons.Symbol.AppSettings }
    val background by vector { MiuixIcons.Symbol.Background }
    val blocklist by vector { MiuixIcons.Symbol.Blocklist }
    val bookmark by vector { MiuixIcons.Symbol.Bookmark }
    val bottomSplitScreen1 by vector { MiuixIcons.Symbol.BottomSplitScreen1 }
    val chevronBackward by vector { MiuixIcons.Symbol.ChevronBackward }
    val chevronForward by vector { MiuixIcons.Symbol.ChevronForward }
    val clockOutline: ImageVector get() = clockOutlineIcon
    val close1 by vector { MiuixIcons.Symbol.Close1 }
    val closeSetCircleBottom by vector { MiuixIcons.Symbol.CloseSetCircleBottom }
    val collapseList by vector { MiuixIcons.Symbol.CollapseList }
    val contacts by vector { MiuixIcons.Symbol.Contacts }
    val contactsBook by vector { MiuixIcons.Symbol.ContactsBook }
    val contactsCircle by vector { MiuixIcons.Symbol.ContactsCircle }
    val copy by vector { MiuixIcons.Symbol.Copy }
    val create by vector { MiuixIcons.Symbol.Create }
    val custom by vector { MiuixIcons.Symbol.Custom }
    val delete by vector { MiuixIcons.Symbol.Delete }
    val desktop by vector { MiuixIcons.Symbol.Desktop }
    val displayBrightness by vector { MiuixIcons.Symbol.DisplayBrightness }
    val document by vector { MiuixIcons.Symbol.Document }
    val download by vector { MiuixIcons.Symbol.Download }
    val edit by vector { MiuixIcons.Symbol.Edit }
    val email by vector { MiuixIcons.Symbol.Email }
    val eyeProtection by vector { MiuixIcons.Symbol.EyeProtection }
    val favoritesFill by vector { MiuixIcons.Symbol.FavoritesFill }
    val file by vector { MiuixIcons.Symbol.File }
    val filter by vector { MiuixIcons.Symbol.Filter }
    val forward by vector { MiuixIcons.Symbol.Forward }
    val gift by vector { MiuixIcons.Symbol.Gift }
    val gridView by vector { MiuixIcons.Symbol.GridView }
    val hapticIntensity by vector { MiuixIcons.Symbol.HapticIntensity }
    val hd by vector { MiuixIcons.Symbol.Hd }
    val help by vector { MiuixIcons.Symbol.Help }
    val hide by vector { MiuixIcons.Symbol.Hide }
    val highlighterPen by vector { MiuixIcons.Symbol.HighlighterPen }
    val homeScreen by vector { MiuixIcons.Symbol.HomeScreen }
    val htmlViewer by vector { MiuixIcons.Symbol.HtmlViewer }
    val idCard by vector { MiuixIcons.Symbol.IdCard }
    val image by vector { MiuixIcons.Symbol.Image }
    val info by vector { MiuixIcons.Symbol.Info }
    val layers by vector { MiuixIcons.Symbol.Layers }
    val leftSplitScreen1 by vector { MiuixIcons.Symbol.LeftSplitScreen1 }
    val likeSelected by vector { MiuixIcons.Symbol.LikeSelected }
    val link by vector { MiuixIcons.Symbol.Link }
    val listView by vector { MiuixIcons.Symbol.ListView }
    val lock by vector { MiuixIcons.Symbol.Lock }
    val mapAlbum by vector { MiuixIcons.Symbol.MapAlbum }
    val menu by vector { MiuixIcons.Symbol.Menu }
    val more by vector { MiuixIcons.Symbol.More }
    val motionPhoto by vector { MiuixIcons.Symbol.MotionPhoto }
    val myDevice by vector { MiuixIcons.Symbol.MyDevice }
    val notes by vector { MiuixIcons.Symbol.Notes }
    val notesFill by vector { MiuixIcons.Symbol.NotesFill }
    val notifications by vector { MiuixIcons.Symbol.Notifications }
    val ok by vector { MiuixIcons.Symbol.Ok }
    val openWithOtherApp by vector { MiuixIcons.Symbol.OpenWithOtherApp }
    val outlineLike: ImageVector get() = outlineLikeIcon
    val privacySecurity by vector { MiuixIcons.Symbol.PrivacySecurity }
    val processor by vector { MiuixIcons.Symbol.Processor }
    val recent by vector { MiuixIcons.Symbol.Recent }
    val refresh by vector { MiuixIcons.Symbol.Refresh }
    val remove2 by vector { MiuixIcons.Symbol.Remove2 }
    val removeContact by vector { MiuixIcons.Symbol.RemoveContact }
    val rename by vector { MiuixIcons.Symbol.Rename }
    val reply by vector { MiuixIcons.Symbol.Reply }
    val report by vector { MiuixIcons.Symbol.Report }
    val reset by vector { MiuixIcons.Symbol.Reset }
    val rotateLeft by vector { MiuixIcons.Symbol.RotateLeft }
    val schedule by vector { MiuixIcons.Symbol.Schedule }
    val screenSize by vector { MiuixIcons.Symbol.ScreenSize }
    val search by vector { MiuixIcons.Symbol.Search }
    val security2 by vector { MiuixIcons.Symbol.Security2 }
    val send by vector { MiuixIcons.Symbol.Send }
    val settings by vector { MiuixIcons.Symbol.Settings }
    val share by vector { MiuixIcons.Symbol.Share }
    val sharedMembers by vector { MiuixIcons.Symbol.SharedMembers }
    val show by vector { MiuixIcons.Symbol.Show }
    val slideshow by vector { MiuixIcons.Symbol.Slideshow }
    val smile by vector { MiuixIcons.Symbol.Smile }
    val sort1 by vector { MiuixIcons.Symbol.Sort1 }
    val soundVibration by vector { MiuixIcons.Symbol.SoundVibration }
    val tags by vector { MiuixIcons.Symbol.Tags }
    val theme by vector { MiuixIcons.Symbol.Theme }
    val topSplitScreen1 by vector { MiuixIcons.Symbol.TopSplitScreen1 }
    val translate by vector { MiuixIcons.Symbol.Translate }
    val tune by vector { MiuixIcons.Symbol.Tune }
    val update by vector { MiuixIcons.Symbol.Update }
    val verticalSplit by vector { MiuixIcons.Symbol.VerticalSplit }

    private fun vector(symbol: () -> VariableSymbol): Lazy<ImageVector> =
        lazy { symbol().toImageVector(defaultSize = 28.dp) }
}
