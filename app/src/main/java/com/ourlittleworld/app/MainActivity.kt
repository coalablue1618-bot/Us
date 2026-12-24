package com.ourlittleworld.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.floor

private val navy = Color(0xFF171B30)
private val lavender = Color(0xFFD8CCFF)
private val sky = Color(0xFFB9D8FF)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AtelierApp() } }
}

@Composable
fun AtelierApp() {
 var size by remember { mutableIntStateOf(32) }
 var color by remember { mutableStateOf(Color(0xFF8E9EFF)) }
 var tool by remember { mutableStateOf("Lápis") }
 var pixels by remember(size) { mutableStateOf(mutableMapOf<Pair<Int,Int>, Color>()) }
 val palette = listOf(Color(0xFF171B30), Color.White, sky, lavender, Color(0xFF8E9EFF), Color(0xFFB6E3D2), Color(0xFFFFB7CE), Color(0xFFFFD58A))
 MaterialTheme(colorScheme = darkColorScheme(primary=lavender, secondary=sky, background=navy, surface=Color(0xFF242941))) {
  Scaffold(containerColor=navy, topBar={ TopAppBar(title={ Text("Our Little World  ✦  Ateliê") }, colors=TopAppBarDefaults.topAppBarColors(containerColor=navy, titleContentColor=lavender)) }) { pad ->
   Column(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
    Text("Seu pequeno estúdio de pixel art", color=sky, style=MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     listOf(16,32,64).forEach { n -> FilterChip(selected=size==n,onClick={size=n;pixels=mutableMapOf()},label={Text("${n}×${n}")}) }
     Spacer(Modifier.weight(1f))
     TextButton(onClick={pixels.clear()}) { Text("Limpar") }
    }
    Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF20263D), RoundedCornerShape(18.dp)).padding(8.dp)) {
     Canvas(Modifier.fillMaxSize().pointerInput(size,tool,color) {
      detectTapGestures { p -> val cell=minOf(this.size.width,this.size.height)/size; val x=floor((p.x-(this.size.width-cell*size)/2)/cell).toInt(); val y=floor((p.y-(this.size.height-cell*size)/2)/cell).toInt(); if(x in 0 until size && y in 0 until size) { pixels=pixels.toMutableMap().apply { if(tool=="Borracha") remove(x to y) else put(x to y,color) } } }
     }.pointerInput(size,tool,color) {
      detectDragGestures { change, _ -> val cell=minOf(this.size.width,this.size.height)/size; val x=floor((change.position.x-(this.size.width-cell*size)/2)/cell).toInt(); val y=floor((change.position.y-(this.size.height-cell*size)/2)/cell).toInt(); if(x in 0 until size && y in 0 until size) pixels=pixels.toMutableMap().apply { if(tool=="Borracha") remove(x to y) else put(x to y,color) } }
     }) {
      val cell=minOf(this.size.width,this.size.height)/size; val left=(this.size.width-cell*size)/2; val top=(this.size.height-cell*size)/2
      drawRect(Color(0xFF303751),Offset(left,top),androidx.compose.ui.geometry.Size(cell*size,cell*size))
      for(i in 0..size) { drawLine(Color(0xFF414966),Offset(left+i*cell,top),Offset(left+i*cell,top+cell*size),.5f); drawLine(Color(0xFF414966),Offset(left,top+i*cell),Offset(left+cell*size,top+i*cell),.5f) }
      pixels.forEach { (p,c) -> drawRect(c,Offset(left+p.first*cell,top+p.second*cell),androidx.compose.ui.geometry.Size(cell,cell)) }
     }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     listOf("Lápis","Borracha").forEach { t -> FilterChip(selected=tool==t,onClick={tool=t},label={Text(t)},leadingIcon={Icon(if(t=="Lápis") Icons.Default.Edit else Icons.Default.AutoFixOff,null)}) }
     Spacer(Modifier.weight(1f))
     Text("Toque para desenhar",color=sky,style=MaterialTheme.typography.labelMedium)
    }
    LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(palette) { c -> Surface(onClick={color=c;tool="Lápis"},shape=RoundedCornerShape(50),color=c,border=if(color==c) androidx.compose.foundation.BorderStroke(3.dp,Color.White) else null,modifier=Modifier.size(34.dp)) {} } }
    Text("Feito com carinho para vocês dois  ♥",color=lavender,style=MaterialTheme.typography.bodySmall)
   }
  }
 }
}
