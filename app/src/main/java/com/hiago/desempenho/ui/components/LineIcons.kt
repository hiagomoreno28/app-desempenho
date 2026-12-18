package com.hiago.desempenho.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Support
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Ícones de linha no lugar dos emoji (guia unslop). O banco e os backups continuam
 * guardando o emoji; só a tela troca. Emoji sem par aqui continua aparecendo como emoji.
 */
object LineIcons {
    private val map: Map<String, ImageVector> = mapOf(
        "✅" to Icons.Rounded.CheckCircle, "💧" to Icons.Rounded.WaterDrop, "📚" to Icons.AutoMirrored.Rounded.MenuBook,
        "🏃" to Icons.AutoMirrored.Rounded.DirectionsRun, "🏋️" to Icons.Rounded.FitnessCenter, "💪" to Icons.Rounded.FitnessCenter,
        "🧘" to Icons.Rounded.SelfImprovement, "😴" to Icons.Rounded.Bedtime, "🥗" to Icons.Rounded.Restaurant, "🍎" to Icons.Rounded.Restaurant,
        "✍️" to Icons.Rounded.Edit, "🎯" to Icons.Rounded.TrackChanges, "💰" to Icons.Rounded.Payments, "💸" to Icons.Rounded.Payments,
        "🪙" to Icons.Rounded.Savings, "🎸" to Icons.Rounded.MusicNote, "🧹" to Icons.Rounded.CleaningServices, "💊" to Icons.Rounded.Medication,
        "📵" to Icons.Rounded.PhonelinkErase, "🙏" to Icons.Rounded.VolunteerActivism, "⚖️" to Icons.Rounded.MonitorWeight,
        "⚡" to Icons.Rounded.Bolt, "🎓" to Icons.Rounded.School, "📝" to Icons.Rounded.EditNote, "🎬" to Icons.Rounded.Movie,
        "❤️" to Icons.Rounded.Favorite, "🚭" to Icons.Rounded.SmokeFree, "🧠" to Icons.Rounded.Psychology, "☕" to Icons.Rounded.LocalCafe,
        "🚶" to Icons.AutoMirrored.Rounded.DirectionsWalk, "🛏️" to Icons.Rounded.Hotel, "📖" to Icons.Rounded.AutoStories,
        "📗" to Icons.Rounded.AutoStories, "📕" to Icons.Rounded.AutoStories, "💼" to Icons.Rounded.Work,
        "🗣️" to Icons.Rounded.RecordVoiceOver, "🎮" to Icons.Rounded.SportsEsports, "📱" to Icons.Rounded.Smartphone,
        "🧾" to Icons.Rounded.Receipt, "🌙" to Icons.Rounded.DarkMode, "☀️" to Icons.Rounded.LightMode, "🏠" to Icons.Rounded.Home,
        "⭐" to Icons.Rounded.Star, "🌱" to Icons.Rounded.Eco, "🏦" to Icons.Rounded.AccountBalance, "📈" to Icons.AutoMirrored.Rounded.TrendingUp,
        "🔁" to Icons.Rounded.Repeat, "🔎" to Icons.Rounded.Search, "📷" to Icons.Rounded.PhotoCamera, "⏸️" to Icons.Rounded.Pause,
        "🔥" to Icons.Rounded.LocalFireDepartment, "🛒" to Icons.Rounded.ShoppingCart, "🛍️" to Icons.Rounded.LocalMall,
        "💡" to Icons.Rounded.Lightbulb, "⏳" to Icons.Rounded.HourglassEmpty, "🧭" to Icons.Rounded.Explore, "🗂️" to Icons.Rounded.Folder,
        "📁" to Icons.Rounded.Folder, "🍅" to Icons.Rounded.Timer, "🧊" to Icons.Rounded.AcUnit, "🛡️" to Icons.Rounded.Shield,
        "🛟" to Icons.Rounded.Support, "🚿" to Icons.Rounded.Shower, "🚫" to Icons.Rounded.Block, "🛑" to Icons.Rounded.Block,
        "🚌" to Icons.Rounded.DirectionsBus, "🗓️" to Icons.Rounded.Event, "🕰️" to Icons.Rounded.Schedule, "🔗" to Icons.Rounded.Link,
        "🔖" to Icons.Rounded.Bookmark, "🔒" to Icons.Rounded.Lock, "📄" to Icons.Rounded.Description, "📜" to Icons.Rounded.Description,
        "💾" to Icons.Rounded.Save, "👀" to Icons.Rounded.Visibility, "🕊️" to Icons.Rounded.Spa, "🙂" to Icons.Rounded.Mood,
        "😄" to Icons.Rounded.SentimentVerySatisfied, "😐" to Icons.Rounded.SentimentNeutral, "🙁" to Icons.Rounded.SentimentDissatisfied,
        "😞" to Icons.Rounded.SentimentVeryDissatisfied,
    )

    /** O ícone de linha que corresponde ao emoji, ou null se não houver. */
    fun of(emoji: String?): ImageVector? = emoji?.trim()?.let { map[it] ?: map[it.replace("\uFE0F", "")] ?: map[it + "\uFE0F"] }
}
