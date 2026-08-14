package com.example.beaconfinder.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.beaconfinder.ui.theme.ProximityFar
import com.example.beaconfinder.ui.theme.ProximityNear
import com.example.beaconfinder.ui.theme.ProximityOutOfRange
import com.example.beaconfinder.ui.theme.ProximityVeryNear
import com.example.beaconfinder.utils.Proximity
import com.example.beaconfinder.utils.ProximityUtils

@Composable
fun ProximityBadge(proximity: Proximity, modifier: Modifier = Modifier) {
    val color = when (proximity) {
        Proximity.VERY_NEAR -> ProximityVeryNear
        Proximity.NEAR -> ProximityNear
        Proximity.FAR -> ProximityFar
        Proximity.OUT_OF_RANGE -> ProximityOutOfRange
    }
    Text(
        text = ProximityUtils.label(proximity),
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .background(color, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}
