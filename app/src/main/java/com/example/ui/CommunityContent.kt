package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommunityList
import com.example.ui.theme.*
import com.example.viewmodel.DebloaterViewModel

@Composable
fun CommunityContent(viewModel: DebloaterViewModel, modifier: Modifier = Modifier) {
    val lists by viewModel.communityLists.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("COMMUNITY APP LISTS", color = PrimaryPurple, fontSize = 16.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(vertical = 12.dp))
        
        Card(
            colors = CardDefaults.cardColors(containerColor = StatusHighBg),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StatusHigh.copy(alpha=0.3f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = "Warning", tint = StatusHigh, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("These lists are made by other users. Using advanced lists might cause phone issues. Always create a full backup first.", color = StatusHigh, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(lists) { list ->
                CommunityListItem(list, onApply = { viewModel.applyCommunityList(it.id) })
            }
        }
    }
}

@Composable
fun CommunityListItem(list: CommunityList, onApply: (CommunityList) -> Unit) {
    val isAggressive = list.listType == "AGGRESSIVE"
    val typeColor = if (isAggressive) StatusHigh else StatusSafe
    val typeBg = if (isAggressive) StatusHighBg else StatusSafeBg

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(list.listName, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .background(typeBg, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(list.listType, color = typeColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("By ${list.author} • ${list.packageNames.size} Packages", color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        
        Spacer(modifier = Modifier.height(12.dp))
        Text(list.description, color = TextPrimary.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 16.sp)

        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("Safety", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${list.safetyScore}/100", color = if (list.safetyScore > 80) StatusSafe else StatusHigh, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                Column {
                    Text("Effect", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${list.effectivenessScore}/100", color = PrimaryPurple, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                Column {
                    Text("Rating", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(String.format("%.1f ★", list.rating), color = Color(0xFFFFB300), fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
            
            Button(
                onClick = { onApply(list) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("APPLY TO QUEUE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
