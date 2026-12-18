package com.halhill.siparis

import android.os.Bundle
import android.content.Intent
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

private val forest = Color(0xFF064525)
private val leaf = Color(0xFF087C3C)
private val bg = Color(0xFFF7F8F6)
private val orange = Color(0xFFE88B0A)
private val blue = Color(0xFF2168D6)
private val purple = Color(0xFF6735BA)
private data class Order(val id:String,val name:String,val phone:String,val address:String,val products:String,val time:String,val status:String="Yeni")

class MainActivity:ComponentActivity() {
 private val sharedText=mutableStateOf<String?>(null)
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  receiveShare(intent)
  setContent { OrderApp(sharedText.value) { sharedText.value=null } }
 }
 override fun onNewIntent(intent:Intent) {super.onNewIntent(intent);setIntent(intent);receiveShare(intent)}
 private fun receiveShare(intent:Intent?) {
  if(intent?.action==Intent.ACTION_SEND && intent.type=="text/plain") {
   sharedText.value=intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf{it.isNotBlank()}
  }
 }
}

@Composable private fun OrderApp(incomingShare:String?,onShareHandled:()->Unit) {
 val orders= remember { mutableStateListOf<Order>() }
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 var printerAddress by remember { mutableStateOf<String?>(null) }
 var printMessage by remember { mutableStateOf("") }
 var printerChoices by remember { mutableStateOf<List<Pair<String,String>>>(emptyList()) }
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->printMessage=if(granted)"Bluetooth izni verildi; yazıcı listesini yenile." else "Bluetooth izni reddedildi."}
 fun loadPrinters(){
  if(Build.VERSION.SDK_INT>=31 && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){permission.launch(Manifest.permission.BLUETOOTH_CONNECT);return}
  try{printerChoices=ReceiptPrinter.paired(context).map{(it.name?:"Yazıcı") to it.address};printMessage=if(printerChoices.isEmpty())"Önce Android Bluetooth ayarlarından yazıcıyı eşleştir." else "Eşleşmiş yazıcı seç."}
  catch(e:Exception){printMessage=e.message?:"Yazıcılar alınamadı"}
 }
  var selected by remember { mutableStateOf<Order?>(null) }
  var tab by remember { mutableIntStateOf(0) }
 fun sendPrint(o:Order){
  val address=printerAddress
  if(address==null){printMessage="Önce Yazıcı sekmesinden yazıcı seç.";tab=2;selected=null;return}
  val map=o.address.trim().takeIf{ReceiptPrinter.isMapUrl(it)}
  scope.launch {
   printMessage="Baskı gönderiliyor..."
   try{withContext(Dispatchers.IO){
    val device=ReceiptPrinter.paired(context).firstOrNull{it.address==address}?:error("Eşleşmiş yazıcı bulunamadı")
    ReceiptPrinter.print(context,device,PrintOrder(o.id,o.name,o.phone,o.address,o.products,map))
   };printMessage="Baskı yazıcıya gönderildi."}
   catch(e:Exception){printMessage="Baskı hatası: "+(e.message?:"Bilinmeyen hata")}
  }
 }
 var selected by remember { mutableStateOf<Order?>(null) }
 var tab by remember { mutableIntStateOf(0) }
 var filter by remember { mutableStateOf("Yeni") }
 var adding by remember { mutableStateOf(false) }
 var name by remember { mutableStateOf("") }
 var phone by remember { mutableStateOf("") }
 var address by remember { mutableStateOf("") }
 var products by remember { mutableStateOf("") }
 var mapLink by remember { mutableStateOf("") }
 LaunchedEffect(incomingShare) {
  if(!incomingShare.isNullOrBlank()) {
   val lines=incomingShare.lines()
   val url=Regex("""https://[^\\s]+""").find(incomingShare)?.value?.trimEnd('.',',',')')
   mapLink=if(url!=null && ReceiptPrinter.isMapUrl(url))url else ""
   val phoneMatch=Regex("""(?:\\+90|0)?5\\d{9}""").find(incomingShare.replace(" ","").replace("-",""))?.value
   phone=phoneMatch?:""
   val nameLine=lines.firstOrNull{it.contains("ad soyad",true)||it.contains("müşteri",true)}
   name=nameLine?.substringAfter(':',"")?.trim().orEmpty()
   address=lines.firstOrNull{it.contains("adres",true)}?.substringAfter(':',"")?.trim().orEmpty()
   products=lines.filter{it.isNotBlank() && it!=nameLine && !it.contains("adres",true) && !it.contains("telefon",true) && !it.contains("konum",true) && !it.startsWith("http")}.joinToString("\\n").ifBlank{incomingShare}
   adding=true
   onShareHandled()
  }
 }
 val current=selected?.let { item -> orders.find { it.id==item.id } ?:item }
 MaterialTheme(colorScheme=lightColorScheme(primary=forest,background=bg)) {
 Scaffold(containerColor=bg,topBar={
  Column(Modifier.fillMaxWidth().background(forest).padding(horizontal=18.dp, vertical=18.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically) {
    if(current!=null) IconButton(onClick={selected=null}) {Icon(Icons.Outlined.ArrowBack,"Geri",tint=Color.White)}
    else Text("◉",color=Color(0xFFB5DB5B),fontSize=32.sp)
    Spacer(Modifier.width(8.dp))
    Column(Modifier.weight(1f)) {
     Text(if(current==null) "Hal&Hill.Co" else "Sipariş Detayı",fontWeight=FontWeight.ExtraBold,color=Color.White,fontSize=23.sp)
     if(current==null) Text("Sipariş Yönetimi",color=Color.White.copy(alpha=.8f),fontSize=12.sp)
    }
    Icon(Icons.Outlined.Notifications,"Bildirimler",tint=Color.White)
   }
  }
 },bottomBar={
  if(current==null) NavigationBar(containerColor=forest) {
   listOf("Siparişler","Geçmiş","Yazıcı","Ayarlar").forEachIndexed { i,label ->
    NavigationBarItem(selected=tab==i,onClick={tab=i},icon={
     Icon(when(i){0->Icons.Outlined.Home;1->Icons.Outlined.History;2->Icons.Outlined.Print;else->Icons.Outlined.Settings},label)
    },label={Text(label)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Color.White,selectedTextColor=Color.White,unselectedIconColor=Color.White,unselectedTextColor=Color.White,indicatorColor=leaf))
   }
  }
 }) { padding ->
  Column(Modifier.fillMaxSize().padding(padding).padding(10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
   if(current!=null) {
    if(printMessage.isNotBlank()) Text(printMessage,color=forest)
    Card(colors=CardDefaults.cardColors(containerColor=Color.White),modifier=Modifier.fillMaxWidth()) {
     Column(Modifier.padding(16.dp)) {
      Row(verticalAlignment=Alignment.CenterVertically) {
       Icon(Icons.Outlined.ShoppingCart,null,tint=leaf)
       Spacer(Modifier.width(8.dp))
       Text("#"+current.id,fontSize=24.sp,fontWeight=FontWeight.ExtraBold,modifier=Modifier.weight(1f))
       StatusChip(current.status)
      }
      Text("Sipariş bilgileri",color=Color.Gray)
     }
    }
    Section("Müşteri Bilgileri") {
     Field("Ad Soyad",current.name)
     Field("Telefon",current.phone.ifBlank{"Belirtilmedi"})
     Field("Adres",current.address.ifBlank{"Belirtilmedi"})
     Field("Konum","Harita QR kodu için doğrulanmış konum gerekli")
    }
    Section("Sipariş İçeriği") {Text(current.products,fontSize=16.sp,fontWeight=FontWeight.Medium)}
    Button(onClick={sendPrint(current)},modifier=Modifier.fillMaxWidth().height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=forest)) {
     Icon(Icons.Outlined.Print,null);Spacer(Modifier.width(8.dp));Text("58 mm Fiş Yazdır")
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
     listOf(Triple("Hazırlanıyor",orange,"Hazırlanıyor"),Triple("Hazır",blue,"Hazır"),Triple("Teslim Edildi",leaf,"Teslim Edildi")).forEach { (label,color,value)->
      Button(onClick={val index=orders.indexOfFirst{it.id==current.id};if(index>=0)orders[index]=current.copy(status=value)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=2.dp),colors=ButtonDefaults.buttonColors(containerColor=color)) {Text(label,fontSize=11.sp,maxLines=1)}
     }
    }
   } else when(tab) {
    0 -> {
     Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
      Metric("Yeni Sipariş",orders.count{it.status=="Yeni"},leaf,Modifier.weight(1f))
      Metric("Hazırlanıyor",orders.count{it.status=="Hazırlanıyor"},orange,Modifier.weight(1f))
      Metric("Hazır",orders.count{it.status=="Hazır"},blue,Modifier.weight(1f))
      Metric("Toplam",orders.size,purple,Modifier.weight(1f))
     }
     Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
      listOf("Yeni","Hazırlanıyor","Hazır").forEach { label ->
       FilterChip(selected=filter==label,onClick={filter=label},label={Text(label+" ("+orders.count{it.status==label}+")",fontSize=11.sp)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=forest,selectedLabelColor=Color.White))
      }
     }
     Button(onClick={adding=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=forest)){Icon(Icons.Outlined.Add,null);Text(" Yeni Sipariş Ekle")}
     val visible=orders.filter{it.status==filter}
     if(visible.isEmpty()) Text("Bu durumda henüz sipariş yok.",color=Color.Gray)
     LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)) {
      items(visible,key={it.id}) { order ->
       Card(onClick={selected=order},colors=CardDefaults.cardColors(containerColor=Color.White),border=BorderStroke(1.dp,Color(0xFFDDE3DB)),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
         Row(verticalAlignment=Alignment.CenterVertically) {
          Icon(Icons.Outlined.ShoppingCart,null,tint=leaf)
          Spacer(Modifier.width(9.dp))
          Column(Modifier.weight(1f)) {
           Text("#"+order.id+"    "+order.time,fontWeight=FontWeight.Bold)
           Text(order.name,fontWeight=FontWeight.Bold)
          }
          StatusChip(order.status)
         }
         Text("☎ "+order.phone.ifBlank{"Telefon belirtilmedi"},fontSize=13.sp)
         Text("⌖ "+order.address.ifBlank{"Adres belirtilmedi"},fontSize=13.sp,maxLines=2)
         HorizontalDivider()
         Text("♧ "+order.products,fontSize=13.sp)
        }
       }
      }
     }
    }
    1 -> {Text("Geçmiş",fontSize=24.sp,fontWeight=FontWeight.Bold);orders.filter{it.status=="Teslim Edildi"}.forEach { Text("#"+it.id+" · "+it.name) }}
    2 -> {
     Text("Bluetooth Yazıcı",fontSize=24.sp,fontWeight=FontWeight.Bold)
     Button(onClick={loadPrinters()}){Text("Eşleşmiş Yazıcıları Listele")}
     printerChoices.forEach { (label,address)->
      Card(onClick={printerAddress=address;printMessage="Seçilen yazıcı: "+label},modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
       Text((if(printerAddress==address)"✓ " else "")+label+" · "+address,modifier=Modifier.padding(14.dp))
      }
     }
     Text(printMessage)
    }
    else -> {Text("Ayarlar",fontSize=24.sp,fontWeight=FontWeight.Bold);Text("Hal&Hill.Co Sipariş Yönetimi")}
   }
  }
 }
 if(adding) AlertDialog(onDismissRequest={adding=false},title={Text("Yeni Sipariş")},text={
  Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
   OutlinedTextField(name,{name=it},label={Text("Ad Soyad")})
   OutlinedTextField(phone,{phone=it},label={Text("Telefon")})
   OutlinedTextField(address,{address=it},label={Text("Adres")})
   OutlinedTextField(products,{products=it},label={Text("Ürünler ve miktarlar")})
   OutlinedTextField(mapLink,{mapLink=it},label={Text("Harita bağlantısı (isteğe bağlı)")})
  }
 },confirmButton={TextButton(enabled=name.isNotBlank()&&products.isNotBlank(),onClick={
  val id=(orders.size+1).toString().padStart(4,'0')
  val time=java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(java.util.Date())
  orders.add(Order(id,name,phone,if(mapLink.isNotBlank()) mapLink else address,products,time))
  name="";phone="";address="";products="";mapLink="";adding=false
 }){Text("Kaydet")}},dismissButton={TextButton(onClick={adding=false}){Text("Vazgeç")}})
 }
}
@Composable private fun Metric(label:String,value:Int,color:Color,modifier:Modifier=Modifier) {
 Card(modifier=modifier.height(84.dp),colors=CardDefaults.cardColors(containerColor=color),shape=RoundedCornerShape(9.dp)) {
  Column(Modifier.fillMaxSize().padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
   Text(value.toString(),color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=23.sp)
   Text(label,color=Color.White,fontSize=10.sp,maxLines=1)
  }
 }
}
@Composable private fun StatusChip(value:String) {
 val color=when(value){"Hazır"->blue;"Hazırlanıyor"->orange;"Teslim Edildi"->leaf;else->Color(0xFFFFD76B)}
 Surface(color=color,shape=RoundedCornerShape(50)) {Text(value,modifier=Modifier.padding(horizontal=10.dp,vertical=5.dp),fontSize=11.sp,color=if(value=="Yeni")Color.Black else Color.White)}
}
@Composable private fun Section(title:String,body:@Composable ColumnScope.()->Unit) {
 Card(colors=CardDefaults.cardColors(containerColor=Color.White),modifier=Modifier.fillMaxWidth(),border=BorderStroke(1.dp,Color(0xFFE0E4DF))) {
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   Text(title,fontSize=16.sp,fontWeight=FontWeight.Bold,color=forest)
   HorizontalDivider()
   body()
  }
 }
}
@Composable private fun Field(label:String,value:String) {
 Row {Text(label+" : ",fontSize=13.sp,fontWeight=FontWeight.Bold,modifier=Modifier.width(88.dp));Text(value,fontSize=13.sp)}
}
