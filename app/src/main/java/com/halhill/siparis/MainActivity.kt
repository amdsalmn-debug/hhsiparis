package com.halhill.siparis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val green = Color(0xFF164B35)
private val pale = Color(0xFFF6F8F5)
private data class Order(val id: String, val customer: String, val products: String, val phone: String = "", val address: String = "", val status: String = "Yeni")

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { HalHillApp() } }
}

@Composable fun HalHillApp() {
 var tab by remember { mutableStateOf(0) }
 var selected by remember { mutableStateOf<Order?>(null) }
 var add by remember { mutableStateOf(false) }
 var customer by remember { mutableStateOf("") }
 var phone by remember { mutableStateOf("") }
 var address by remember { mutableStateOf("") }
 var products by remember { mutableStateOf("") }
 val orders = remember { mutableStateListOf<Order>() }
 MaterialTheme(colorScheme = lightColorScheme(primary = green, background = pale)) {
  Scaffold(
   topBar = { Surface(color = green) { Column(Modifier.fillMaxWidth().padding(20.dp)) {
    Text("Hal&Hill.Co", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text("Sipariş Yönetimi", color = Color.White.copy(alpha = .8f))
   } } },
   bottomBar = { NavigationBar { listOf("Siparişler","Geçmiş","Yazıcı","Ayarlar").forEachIndexed { index, name ->
    NavigationBarItem(selected = tab == index, onClick = { tab = index; selected = null }, icon = {
     Icon(when(index) { 0 -> Icons.Outlined.ReceiptLong; 1 -> Icons.Outlined.History; 2 -> Icons.Outlined.Print; else -> Icons.Outlined.Settings }, contentDescription = name)
    }, label = { Text(name) })
   } } }
  ) { pad ->
   Column(Modifier.fillMaxSize().background(pale).padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (selected != null) {
     TextButton(onClick = { selected = null }) { Text("← Siparişlere dön") }
     Text("Sipariş #${selected!!.id}", fontSize = 23.sp, fontWeight = FontWeight.Bold)
     Detail("Alıcı", selected!!.customer)
     Detail("Telefon", selected!!.phone.ifBlank { "Belirtilmedi" })
     Detail("Adres", selected!!.address.ifBlank { "Belirtilmedi" })
     Detail("Ürünler", selected!!.products)
     Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Yazdır (Bluetooth bağlantısı bekleniyor)") }
    } else when(tab) {
     0 -> {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
       Text("Yeni Siparişler", fontSize = 22.sp, fontWeight = FontWeight.Bold)
       Button(onClick = { add = true }) { Text("+ Sipariş Ekle") }
      }
      Text("${orders.size} yeni sipariş", color = green)
      if(orders.isEmpty()) Text("Henüz sipariş yok. İlk siparişi ekleyebilirsin.", color = Color.Gray)
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(orders) { order ->
       Card(onClick = { selected = order }, colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
         Text("#${order.id} · ${order.customer}", fontWeight = FontWeight.Bold)
         Spacer(Modifier.height(6.dp)); Text(order.products)
         Text(order.status, color = green)
        }
       }
      } }
     }
     1 -> { Text("Sipariş Geçmişi", fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("Tamamlanan siparişler burada listelenecek.") }
     2 -> { Text("Bluetooth Yazıcı", fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("58 mm yazıcı eşleştirme ve baskı entegrasyonu henüz bağlı değil.") }
     else -> { Text("Ayarlar", fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("Hal&Hill.Co · Sipariş Yönetimi") }
    }
   }
  }
  if(add) AlertDialog(onDismissRequest = { add = false }, title = { Text("Yeni Sipariş") }, text = {
   Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(customer, {customer=it}, label={Text("Ad Soyad")})
    OutlinedTextField(phone, {phone=it}, label={Text("Telefon")})
    OutlinedTextField(address, {address=it}, label={Text("Adres / Konum bağlantısı")})
    OutlinedTextField(products, {products=it}, label={Text("Ürünler ve miktarlar")})
   }
  }, confirmButton = { TextButton(enabled=customer.isNotBlank() && products.isNotBlank(), onClick={
   orders.add(Order((orders.size+1).toString().padStart(4,'0'),customer,products,phone,address))
   customer=""; phone=""; address=""; products=""; add=false
  }) {Text("Kaydet")} }, dismissButton = {TextButton(onClick={add=false}){Text("Vazgeç")}} )
 }
}

@Composable private fun Detail(label: String, value: String) {
 Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
  Column(Modifier.padding(16.dp)) { Text(label, color = green, fontWeight = FontWeight.Bold); Text(value) }
 }
}
