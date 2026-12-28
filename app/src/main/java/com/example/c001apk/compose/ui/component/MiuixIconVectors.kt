package com.example.c001apk.compose.ui.component

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.AiSummary
import top.yukonga.miuix.kmp.icon.symbol.AppData
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Awareness
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.Blocklist
import top.yukonga.miuix.kmp.icon.symbol.Bookmark
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Close2
import top.yukonga.miuix.kmp.icon.symbol.CloseSetCircleBottom
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.ColorFilter
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.EditSubtitle
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.EyeProtection
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.Gift
import top.yukonga.miuix.kmp.icon.symbol.GlobalVpn
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Install
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.LightDarkMode
import top.yukonga.miuix.kmp.icon.symbol.Like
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
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.PrivacyProtectionWatermark
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Remove2
import top.yukonga.miuix.kmp.icon.symbol.RemoveContact
import top.yukonga.miuix.kmp.icon.symbol.Reply
import top.yukonga.miuix.kmp.icon.symbol.Report
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.RotateLeft
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.ScheduleManagement
import top.yukonga.miuix.kmp.icon.symbol.ScreenSize
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SharedMembers
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.SignalStrength
import top.yukonga.miuix.kmp.icon.symbol.Slideshow
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.SubnetMask
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.TimeLapse
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen2
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.Waiting
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector

// 导航和设置项接收 ImageVector，同一符号只转换一次。
internal object MiuixIconVectors {
    val add by vector { MiuixIcons.Symbol.Add }
    val addCircle by vector { MiuixIcons.Symbol.AddCircle }
    val ai by vector { MiuixIcons.Symbol.Ai }
    val aiSummary by vector { MiuixIcons.Symbol.AiSummary }
    val appData by vector { MiuixIcons.Symbol.AppData }
    val appSettings by vector { MiuixIcons.Symbol.AppSettings }
    val awareness by vector { MiuixIcons.Symbol.Awareness }
    val background by vector { MiuixIcons.Symbol.Background }
    val backup by vector { MiuixIcons.Symbol.Backup }
    val blocklist by vector { MiuixIcons.Symbol.Blocklist }
    val bookmark by vector { MiuixIcons.Symbol.Bookmark }
    val bottomSplitScreen2 by vector { MiuixIcons.Symbol.BottomSplitScreen2 }
    val chevronBackward by vector { MiuixIcons.Symbol.ChevronBackward }
    val chevronForward by vector { MiuixIcons.Symbol.ChevronForward }
    val close1 by vector { MiuixIcons.Symbol.Close1 }
    val close2 by vector { MiuixIcons.Symbol.Close2 }
    val closeSetCircleBottom by vector { MiuixIcons.Symbol.CloseSetCircleBottom }
    val collapseList by vector { MiuixIcons.Symbol.CollapseList }
    val colorFilter by vector { MiuixIcons.Symbol.ColorFilter }
    val contacts by vector { MiuixIcons.Symbol.Contacts }
    val contactsBook by vector { MiuixIcons.Symbol.ContactsBook }
    val contactsCircle by vector { MiuixIcons.Symbol.ContactsCircle }
    val copy by vector { MiuixIcons.Symbol.Copy }
    val delete by vector { MiuixIcons.Symbol.Delete }
    val desktop by vector { MiuixIcons.Symbol.Desktop }
    val document by vector { MiuixIcons.Symbol.Document }
    val download by vector { MiuixIcons.Symbol.Download }
    val edit by vector { MiuixIcons.Symbol.Edit }
    val editSubtitle by vector { MiuixIcons.Symbol.EditSubtitle }
    val email by vector { MiuixIcons.Symbol.Email }
    val eyeProtection by vector { MiuixIcons.Symbol.EyeProtection }
    val favorites by vector { MiuixIcons.Symbol.Favorites }
    val favoritesFill by vector { MiuixIcons.Symbol.FavoritesFill }
    val file by vector { MiuixIcons.Symbol.File }
    val filter by vector { MiuixIcons.Symbol.Filter }
    val folder by vector { MiuixIcons.Symbol.Folder }
    val forward by vector { MiuixIcons.Symbol.Forward }
    val gift by vector { MiuixIcons.Symbol.Gift }
    val globalVpn by vector { MiuixIcons.Symbol.GlobalVpn }
    val gridView by vector { MiuixIcons.Symbol.GridView }
    val hd by vector { MiuixIcons.Symbol.Hd }
    val help by vector { MiuixIcons.Symbol.Help }
    val hide by vector { MiuixIcons.Symbol.Hide }
    val homeScreen by vector { MiuixIcons.Symbol.HomeScreen }
    val idCard by vector { MiuixIcons.Symbol.IdCard }
    val image by vector { MiuixIcons.Symbol.Image }
    val info by vector { MiuixIcons.Symbol.Info }
    val install by vector { MiuixIcons.Symbol.Install }
    val layers by vector { MiuixIcons.Symbol.Layers }
    val leftSplitScreen1 by vector { MiuixIcons.Symbol.LeftSplitScreen1 }
    val lightDarkMode by vector { MiuixIcons.Symbol.LightDarkMode }
    val like by vector { MiuixIcons.Symbol.Like }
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
    val notifications by vector { MiuixIcons.Symbol.Notifications }
    val ok by vector { MiuixIcons.Symbol.Ok }
    val openWithOtherApp by vector { MiuixIcons.Symbol.OpenWithOtherApp }
    val phoneBackupRestore by vector { MiuixIcons.Symbol.PhoneBackupRestore }
    val pin by vector { MiuixIcons.Symbol.Pin }
    val privacyProtectionWatermark by vector { MiuixIcons.Symbol.PrivacyProtectionWatermark }
    val processor by vector { MiuixIcons.Symbol.Processor }
    val recent by vector { MiuixIcons.Symbol.Recent }
    val refresh by vector { MiuixIcons.Symbol.Refresh }
    val remove2 by vector { MiuixIcons.Symbol.Remove2 }
    val removeContact by vector { MiuixIcons.Symbol.RemoveContact }
    val reply by vector { MiuixIcons.Symbol.Reply }
    val report by vector { MiuixIcons.Symbol.Report }
    val reset by vector { MiuixIcons.Symbol.Reset }
    val rotateLeft by vector { MiuixIcons.Symbol.RotateLeft }
    val schedule by vector { MiuixIcons.Symbol.Schedule }
    val scheduleManagement by vector { MiuixIcons.Symbol.ScheduleManagement }
    val screenSize by vector { MiuixIcons.Symbol.ScreenSize }
    val search by vector { MiuixIcons.Symbol.Search }
    val security2 by vector { MiuixIcons.Symbol.Security2 }
    val send by vector { MiuixIcons.Symbol.Send }
    val settings by vector { MiuixIcons.Symbol.Settings }
    val share by vector { MiuixIcons.Symbol.Share }
    val sharedMembers by vector { MiuixIcons.Symbol.SharedMembers }
    val show by vector { MiuixIcons.Symbol.Show }
    val sidebar by vector { MiuixIcons.Symbol.Sidebar }
    val signalStrength by vector { MiuixIcons.Symbol.SignalStrength }
    val slideshow by vector { MiuixIcons.Symbol.Slideshow }
    val smile by vector { MiuixIcons.Symbol.Smile }
    val sort1 by vector { MiuixIcons.Symbol.Sort1 }
    val subnetMask by vector { MiuixIcons.Symbol.SubnetMask }
    val tags by vector { MiuixIcons.Symbol.Tags }
    val theme by vector { MiuixIcons.Symbol.Theme }
    val timeLapse by vector { MiuixIcons.Symbol.TimeLapse }
    val topSplitScreen2 by vector { MiuixIcons.Symbol.TopSplitScreen2 }
    val translate by vector { MiuixIcons.Symbol.Translate }
    val tune by vector { MiuixIcons.Symbol.Tune }
    val update by vector { MiuixIcons.Symbol.Update }
    val waiting by vector { MiuixIcons.Symbol.Waiting }

    private fun vector(symbol: () -> VariableSymbol): Lazy<ImageVector> =
        lazy { symbol().toImageVector(defaultSize = 28.dp) }
}
