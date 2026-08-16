package org.rag.documentsummarizer.home.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import documentsummarizer.feature.generated.resources.Res
import documentsummarizer.feature.generated.resources.ic_app_logo
import documentsummarizer.feature.generated.resources.ic_chevron_left
import documentsummarizer.feature.generated.resources.ic_chevron_right
import documentsummarizer.feature.generated.resources.ic_upload
import org.jetbrains.compose.resources.painterResource
import theme.Lavender
import theme.LavenderLight
import theme.PurpleBright
import theme.PurplePrimary
import theme.PurpleSoft

@Preview
@Composable
fun MainScreen(modifier: Modifier= Modifier) {

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier=modifier.fillMaxWidth().heightIn(min = 0.dp,max=500.dp).drawBehind {

                // Purple background
                drawRect(
                    color = PurpleBright
                )

                // White curved bottom
                val curveHeight = (size.height/50.0).dp.toPx()

                val path = Path().apply {
                    moveTo(0f, size.height - curveHeight)

                    quadraticTo(
                        size.width / 2f,
                        size.height - curveHeight * 2f,
                        size.width,
                        size.height - curveHeight
                    )

                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }

                drawPath(
                    path = path,
                    color = Color.White
                )
            }
                .padding(
                    top = 10.dp,
                    bottom = 30.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceAround
        ) {
            Row(
                modifier = modifier.fillMaxWidth().wrapContentHeight().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ){
               Image(
                   painter = painterResource(Res.drawable.ic_app_logo),
                   contentDescription = "App Logo",
                   modifier=modifier.size(50.dp)
                       .padding(8.dp)
                       .background(LavenderLight,RoundedCornerShape(8.dp))
                       .padding(5.dp)
//                       .background(PurplePrimary)
               )
                Column {
                    Text("DocMind",modifier=modifier.padding(top=5.dp), fontWeight = FontWeight.Bold, fontSize = TextUnit(20f,
                        TextUnitType.Sp))
                    Text("Chat with your documents")
                }

            }

            Row(
                modifier = modifier.fillMaxWidth(0.75f).wrapContentHeight().drawBehind {
                    val strokeWidth = 2.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFB8AFF5),
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(
                                    8.dp.toPx(),   // dash length
                                    6.dp.toPx()    // gap
                                )
                            )
                        ),
                        cornerRadius = CornerRadius(20.dp.toPx())
                    )
                },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ){
                Image(
                    painter = painterResource(Res.drawable.ic_upload),
                    contentDescription = "Upload Logo",
                    modifier=modifier.size(50.dp)
                        .padding(8.dp)
                        .background(LavenderLight,RoundedCornerShape(8.dp))
                        .padding(5.dp)
//                       .background(PurplePrimary)
                )
                Column {
                    Text("Open a Document")
                    Text("PDF,DOCX,TXT - upto 50 MB")
                }
                Image(
                    painter = painterResource(Res.drawable.ic_chevron_right),
                    contentDescription = "Upload Logo",
                    modifier=modifier.size(50.dp)
                        .padding(8.dp)
                        .background(LavenderLight,RoundedCornerShape(8.dp))
                        .padding(5.dp)
//                       .background(PurplePrimary)
                )
            }
        }
    }


}