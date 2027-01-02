package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.AiSummary
import top.yukonga.miuix.kmp.icon.symbol.AppData
import top.yukonga.miuix.kmp.icon.symbol.Awareness
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.Blocklist
import top.yukonga.miuix.kmp.icon.symbol.Bookmark
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Clock
import top.yukonga.miuix.kmp.icon.symbol.ClockFill
import top.yukonga.miuix.kmp.icon.symbol.Close
import top.yukonga.miuix.kmp.icon.symbol.CloseSmall
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.ColorFilter
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircleFill
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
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
import top.yukonga.miuix.kmp.icon.symbol.Home
import top.yukonga.miuix.kmp.icon.symbol.HomeFill
import top.yukonga.miuix.kmp.icon.symbol.IdCard
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Install
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.LeftSplitScreenFill
import top.yukonga.miuix.kmp.icon.symbol.LightDarkMode
import top.yukonga.miuix.kmp.icon.symbol.Like
import top.yukonga.miuix.kmp.icon.symbol.LikeFill
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.MapAlbum
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MotionPhoto
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.RemoveCircle
import top.yukonga.miuix.kmp.icon.symbol.RemoveContact
import top.yukonga.miuix.kmp.icon.symbol.Report
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.RotateLeft
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.ScheduleManagement
import top.yukonga.miuix.kmp.icon.symbol.ScreenSize
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SecurityCheck
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.SettingsFill
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SharedMembers
import top.yukonga.miuix.kmp.icon.symbol.Shield
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.SignalStrength
import top.yukonga.miuix.kmp.icon.symbol.Slideshow
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.icon.symbol.Sort
import top.yukonga.miuix.kmp.icon.symbol.SubnetMask
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.TimeLapse
import top.yukonga.miuix.kmp.icon.symbol.TopSplitScreen
import top.yukonga.miuix.kmp.icon.symbol.Translate
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector

internal val LocalMiuixIconSet = compositionLocalOf { MiuixIconSet.Default }

internal val MiuixIconVectors: MiuixIconSet
    @Composable @ReadOnlyComposable get() = LocalMiuixIconSet.current

// 两套图标分别按需构建，切换风格时复用已解析的矢量。
internal class MiuixIconSet private constructor(val isSolar: Boolean) {
    val add by vector(SolarIcons::add) { MiuixIcons.Symbol.Add }
    val addCircle by vector(SolarIcons::addCircle) { MiuixIcons.Symbol.AddCircle }
    val ai by vector(SolarIcons::ai) { MiuixIcons.Symbol.Ai }
    val aiSummary by vector(SolarIcons::aiSummary) { MiuixIcons.Symbol.AiSummary }
    val appData by vector(SolarIcons::appData) { MiuixIcons.Symbol.AppData }
    val appSettings by vector({ settings }) { MiuixIcons.Symbol.SettingsFill }
    val awareness by vector(SolarIcons::awareness) { MiuixIcons.Symbol.Awareness }
    val background by vector(SolarIcons::background) { MiuixIcons.Symbol.Background }
    val backup by vector(SolarIcons::backup) { MiuixIcons.Symbol.Backup }
    val blocklist by vector(SolarIcons::blocklist) { MiuixIcons.Symbol.Blocklist }
    val bookmark by vector(SolarIcons::bookmark) { MiuixIcons.Symbol.Bookmark }
    val bottomSplitScreen2 by vector(SolarIcons::bottomSplitScreen2) { MiuixIcons.Symbol.BottomSplitScreen }
    val chevronBackward by vector(SolarIcons::chevronBackward) { MiuixIcons.Symbol.ChevronBackward }
    val chevronForward by vector(SolarIcons::chevronForward) { MiuixIcons.Symbol.ChevronForward }
    val close1 by vector(SolarIcons::close1) { MiuixIcons.Symbol.Close }
    val close2 by vector(SolarIcons::close2) { MiuixIcons.Symbol.Power }
    val closeSetCircleBottom by vector({ close1 }) { MiuixIcons.Symbol.CloseSmall }
    val collapseList by vector(SolarIcons::collapseList) { MiuixIcons.Symbol.CollapseList }
    val colorFilter by vector(SolarIcons::colorFilter) { MiuixIcons.Symbol.ColorFilter }
    val contacts by vector(SolarIcons::contacts) { MiuixIcons.Symbol.Contacts }
    val contactsBook by vector(SolarIcons::contactsBook) { MiuixIcons.Symbol.ContactsCircle }
    val contactsCircle get() = if (isSolar) contactsBook else selectedProfile
    val copy by vector(SolarIcons::copy) { MiuixIcons.Symbol.Copy }
    val delete by vector(SolarIcons::delete) { MiuixIcons.Symbol.Delete }
    val desktop by vector(SolarIcons::desktop) { MiuixIcons.Symbol.Home }
    val document by vector(SolarIcons::document) { MiuixIcons.Symbol.Document }
    val download by vector(SolarIcons::download) { MiuixIcons.Symbol.Download }
    val edit by vector(SolarIcons::edit) { MiuixIcons.Symbol.Edit }
    val editSubtitle by vector(SolarIcons::editSubtitle) { MiuixIcons.Symbol.EditSubtitle }
    val email by vector(SolarIcons::email) { MiuixIcons.Symbol.Email }
    val eyeProtection by vector(SolarIcons::eyeProtection) { MiuixIcons.Symbol.EyeProtection }
    val favorites by vector(SolarIcons::favorites) { MiuixIcons.Symbol.Favorites }
    val specialFollow get() = if (isSolar) favorites else selectedFollow
    val file by vector(SolarIcons::file) { MiuixIcons.Symbol.File }
    val filter by vector(SolarIcons::filter) { MiuixIcons.Symbol.Filter }
    val folder by vector(SolarIcons::folder) { MiuixIcons.Symbol.Folder }
    val forward by vector(SolarIcons::forward) { MiuixIcons.Symbol.Forward }
    val gift by vector(SolarIcons::gift) { MiuixIcons.Symbol.Gift }
    val globalVpn by vector(SolarIcons::globalVpn) { MiuixIcons.Symbol.GlobalVpn }
    val gridView by vector(SolarIcons::gridView) { MiuixIcons.Symbol.GridView }
    val hd by vector(SolarIcons::hd) { MiuixIcons.Symbol.Hd }
    val help by vector(SolarIcons::help) { MiuixIcons.Symbol.Help }
    val hide by vector(SolarIcons::hide) { MiuixIcons.Symbol.Hide }
    val guest by lazy { if (isSolar) SolarIcons.guest() else contactsCircle }
    val iconStyle by vector(SolarIcons::iconStyle) { MiuixIcons.Symbol.GridView }
    val idCard by vector(SolarIcons::idCard) { MiuixIcons.Symbol.IdCard }
    val image by vector(SolarIcons::image) { MiuixIcons.Symbol.Image }
    val info by vector(SolarIcons::info) { MiuixIcons.Symbol.Info }
    val install by vector(SolarIcons::install) { MiuixIcons.Symbol.Install }
    val layers by vector(SolarIcons::layers) { MiuixIcons.Symbol.Layers }
    val leftSplitScreen1 by vector({ sidebar }) { MiuixIcons.Symbol.LeftSplitScreenFill }
    val lightDarkMode by vector(SolarIcons::lightDarkMode) { MiuixIcons.Symbol.LightDarkMode }
    val like by vector(SolarIcons::like) { MiuixIcons.Symbol.Like }
    val likeSelected by vector({ like }) { MiuixIcons.Symbol.LikeFill }
    val link by vector(SolarIcons::link) { MiuixIcons.Symbol.Link }
    val listView by vector(SolarIcons::listView) { MiuixIcons.Symbol.ListView }
    val lock by vector(SolarIcons::lock) { MiuixIcons.Symbol.Lock }
    val manageAccounts by lazy { if (isSolar) SolarIcons.manageAccounts() else contactsBook }
    val mapAlbum by vector(SolarIcons::mapAlbum) { MiuixIcons.Symbol.MapAlbum }
    val menu by vector(SolarIcons::menu) { MiuixIcons.Symbol.Menu }
    val more by vector(SolarIcons::more) { MiuixIcons.Symbol.More }
    val motionPhoto by vector(SolarIcons::motionPhoto) { MiuixIcons.Symbol.MotionPhoto }
    val myDevice by vector(SolarIcons::myDevice) { MiuixIcons.Symbol.MyDevice }
    val notes by vector(SolarIcons::notes) { MiuixIcons.Symbol.Notes }
    val notifications by vector(SolarIcons::notifications) { MiuixIcons.Symbol.Notifications }
    val ok by vector(SolarIcons::ok) { MiuixIcons.Symbol.Ok }
    val openWithOtherApp by vector(SolarIcons::openWithOtherApp) { MiuixIcons.Symbol.OpenWithOtherApp }
    val phoneBackupRestore by vector(SolarIcons::phoneBackupRestore) { MiuixIcons.Symbol.PhoneBackupRestore }
    val pin by vector(SolarIcons::pin) { MiuixIcons.Symbol.Pin }
    val privacyProtectionWatermark by vector(SolarIcons::privacyProtectionWatermark) { MiuixIcons.Symbol.Shield }
    val processor by vector(SolarIcons::processor) { MiuixIcons.Symbol.Processor }
    val recent by vector(SolarIcons::recent) { MiuixIcons.Symbol.ClockFill }
    val refresh by vector(SolarIcons::refresh) { MiuixIcons.Symbol.Refresh }
    val remove2 by vector(SolarIcons::remove2) { MiuixIcons.Symbol.RemoveCircle }
    val removeContact by vector(SolarIcons::removeContact) { MiuixIcons.Symbol.RemoveContact }
    val reply by vector(SolarIcons::reply) { MiuixIcons.Symbol.Messages }
    val report by vector(SolarIcons::report) { MiuixIcons.Symbol.Report }
    val reset by vector(SolarIcons::reset) { MiuixIcons.Symbol.Reset }
    val rotateLeft by vector(SolarIcons::rotateLeft) { MiuixIcons.Symbol.RotateLeft }
    val schedule by vector(SolarIcons::schedule) { MiuixIcons.Symbol.Schedule }
    val scheduleManagement by vector(SolarIcons::scheduleManagement) { MiuixIcons.Symbol.ScheduleManagement }
    val screenSize by vector(SolarIcons::screenSize) { MiuixIcons.Symbol.ScreenSize }
    val search by vector(SolarIcons::search) { MiuixIcons.Symbol.Search }
    val security2 by vector(SolarIcons::security2) { MiuixIcons.Symbol.SecurityCheck }
    val send by vector(SolarIcons::send) { MiuixIcons.Symbol.Send }
    val settings by vector(SolarIcons::settings) { MiuixIcons.Symbol.Settings }
    val share by vector(SolarIcons::share) { MiuixIcons.Symbol.Share }
    val sharedMembers by vector(SolarIcons::sharedMembers) { MiuixIcons.Symbol.SharedMembers }
    val show by vector(SolarIcons::show) { MiuixIcons.Symbol.Show }
    val sidebar by vector(SolarIcons::sidebar) { MiuixIcons.Symbol.Sidebar }
    val signalStrength by vector(SolarIcons::signalStrength) { MiuixIcons.Symbol.SignalStrength }
    val slideshow by vector(SolarIcons::slideshow) { MiuixIcons.Symbol.Slideshow }
    val smile by vector(SolarIcons::smile) { MiuixIcons.Symbol.Smile }
    val sort1 by vector(SolarIcons::sort1) { MiuixIcons.Symbol.Sort }
    val subnetMask by vector(SolarIcons::subnetMask) { MiuixIcons.Symbol.SubnetMask }
    val tags by vector(SolarIcons::tags) { MiuixIcons.Symbol.Tags }
    val theme by vector(SolarIcons::theme) { MiuixIcons.Symbol.Theme }
    val timeLapse by vector(SolarIcons::timeLapse) { MiuixIcons.Symbol.TimeLapse }
    val topSplitScreen2 by vector(SolarIcons::topSplitScreen2) { MiuixIcons.Symbol.TopSplitScreen }
    val translate by vector(SolarIcons::translate) { MiuixIcons.Symbol.Translate }
    val tune by vector(SolarIcons::tune) { MiuixIcons.Symbol.Tune }
    val update by vector(SolarIcons::update) { MiuixIcons.Symbol.Update }
    val waiting by vector(SolarIcons::waiting) { MiuixIcons.Symbol.Clock }

    // Solar 的填充图形只用于底栏选中项。
    val selectedHome by vector(SolarIcons::selectedHome) { MiuixIcons.Symbol.HomeFill }
    val selectedFollow by vector(SolarIcons::selectedFollow) { MiuixIcons.Symbol.FavoritesFill }
    val selectedProfile by vector(SolarIcons::selectedProfile) { MiuixIcons.Symbol.ContactsCircleFill }

    private fun vector(solar: () -> ImageVector, symbol: () -> VariableSymbol): Lazy<ImageVector> =
        if (isSolar) lazy(solar) else lazy { symbol().toImageVector(defaultSize = 28.dp) }

    companion object {
        val Default = MiuixIconSet(isSolar = false)
        val Solar by lazy { MiuixIconSet(isSolar = true) }
    }
}
