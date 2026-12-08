package com.infogiant.merihealth.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infogiant.merihealth.R
import com.infogiant.merihealth.ui.theme.BrandColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onDismiss: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2200)
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        BrandColors.PinkGradientStart,
                        BrandColors.PinkGradientMid,
                        BrandColors.PinkGradientEnd
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        TextButton(
            onClick = onDismiss,
            colors = ButtonDefaults.textButtonColors(
                containerColor = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Text("Continue", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.custom_app_logo),
                    contentDescription = "meri Health Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "meri Health",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Track your Period, Intimacy, and Pregnancy Like a Pro!",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center
            )
        }

        Surface(
            color = Color.White.copy(alpha = 0.20f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.custom_company_logo),
                    contentDescription = "InfoGiant Pte Ltd Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White)
                        .padding(2.dp)
                )
                Text(
                    text = "Powered by InfoGiant Pte Ltd",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}
