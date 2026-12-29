package com.houvven.guise.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.All
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.CopyEditPoint
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.Prohibit
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Sleep
import top.yukonga.miuix.kmp.icon.symbol.SystemPersonalization
import top.yukonga.miuix.kmp.icon.symbol.SystemUpdate
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

// Decode each symbol once, only when its first consumer is displayed.
internal object GuiseIcons {
    val Add by lazy { MiuixIcons.Symbol.Add.toImageVector() }
    val AppPlaceholder by lazy { MiuixIcons.Symbol.All.toImageVector() }
    val Settings by lazy { MiuixIcons.Symbol.AppSettings.toImageVector() }
    val Licenses by lazy { MiuixIcons.Symbol.Book.toImageVector() }
    private val ChevronBackward by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector() }
    private val ChevronForward by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val CopyEditPoint by lazy { MiuixIcons.Symbol.CopyEditPoint.toImageVector() }
    val Close by lazy { MiuixIcons.Symbol.Close1.toImageVector() }
    val Delete by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val LightMode by lazy { MiuixIcons.Symbol.DisplayBrightness.toImageVector() }
    val Document by lazy { MiuixIcons.Symbol.Document.toImageVector() }
    val OriginalAuthor by lazy { MiuixIcons.Symbol.Edit.toImageVector() }
    val ExpandLess by lazy { MiuixIcons.Symbol.ExpandLess.toImageVector() }
    val ExpandMore by lazy { MiuixIcons.Symbol.ExpandMore1.toImageVector() }
    val Hide by lazy { MiuixIcons.Symbol.Hide.toImageVector() }
    val SourceCode by lazy { MiuixIcons.Symbol.HtmlViewer.toImageVector() }
    val Image by lazy { MiuixIcons.Symbol.Image.toImageVector() }
    val Info by lazy { MiuixIcons.Symbol.Info.toImageVector() }
    val Presets by lazy { MiuixIcons.Symbol.ListView.toImageVector() }
    val More by lazy { MiuixIcons.Symbol.More.toImageVector() }
    val Profile by lazy { MiuixIcons.Symbol.Profile.toImageVector() }
    val Notes by lazy { MiuixIcons.Symbol.Notes.toImageVector(weight = SymbolWeights.Medium) }
    val Unavailable by lazy { MiuixIcons.Symbol.Prohibit.toImageVector() }
    val Randomize by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val Save by lazy { MiuixIcons.Symbol.Save.toImageVector() }
    val QrCode by lazy { MiuixIcons.Symbol.QrCode.toImageVector() }
    val Scan by lazy { MiuixIcons.Symbol.Scan.toImageVector() }
    val Link by lazy { MiuixIcons.Symbol.Link.toImageVector() }
    val Search by lazy { MiuixIcons.Symbol.Search.toImageVector() }
    val Share by lazy { MiuixIcons.Symbol.Share.toImageVector() }
    val DarkMode by lazy { MiuixIcons.Symbol.Sleep.toImageVector() }
    val Palette by lazy { MiuixIcons.Symbol.SystemPersonalization.toImageVector() }
    val Update by lazy { MiuixIcons.Symbol.SystemUpdate.toImageVector() }
    val Options by lazy { MiuixIcons.Symbol.Tune.toImageVector() }
    val Donation by lazy { MiuixIcons.Symbol.Wallet.toImageVector() }

    // Symbol vectors are not auto-mirrored.
    val Back: ImageVector
        @Composable get() = if (LocalLayoutDirection.current == LayoutDirection.Rtl) ChevronForward else ChevronBackward

    val Forward: ImageVector
        @Composable get() = if (LocalLayoutDirection.current == LayoutDirection.Rtl) ChevronBackward else ChevronForward
}
