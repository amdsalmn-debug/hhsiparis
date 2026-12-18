package com.halhill.siparis

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.UUID

data class PrintOrder(val id:String,val name:String,val phone:String,val address:String,val products:String,val mapUrl:String?)
object ReceiptPrinter {
 private val spp=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
 fun paired(context:Context):List<BluetoothDevice> {
  if(Build.VERSION.SDK_INT>=31 && ContextCompat.checkSelfPermission(context,Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED) throw SecurityException("Bluetooth izni gerekli")
  val adapter=context.getSystemService(BluetoothManager::class.java).adapter ?: error("Bluetooth desteklenmiyor")
  return adapter.bondedDevices?.toList() ?: emptyList()
 }
 fun print(context:Context,device:BluetoothDevice,order:PrintOrder) {
  if(Build.VERSION.SDK_INT>=31 && ContextCompat.checkSelfPermission(context,Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED) throw SecurityException("Bluetooth izni gerekli")
  val adapter=context.getSystemService(BluetoothManager::class.java).adapter ?: error("Bluetooth bulunamadı")
  check(adapter.isEnabled){"Bluetooth kapalı"}
  val socket=device.createRfcommSocketToServiceRecord(spp)
  try {
   socket.connect()
   val output=socket.outputStream
   val bytes=ByteArrayOutputStream()
   fun raw(vararg values:Int){values.forEach{bytes.write(it)}}
   fun line(s:String){bytes.write((s+"\n").toByteArray(Charset.forName("CP857")))}
   raw(27,64);raw(27,97,1);raw(27,69,1)
   line("HAL&HILL.CO");raw(27,69,0)
   line("SIPARIS HAZIRLAMA");line("-------------------------------")
   raw(27,97,0)
   line("Siparis: #"+order.id)
   line("Musteri: "+order.name)
   line("Telefon: "+order.phone.ifBlank{"Belirtilmedi"})
   line("Adres: "+order.address.ifBlank{"Belirtilmedi"})
   line("-------------------------------")
   line("URUNLER")
   order.products.lines().filter{it.isNotBlank()}.forEach{line(it.trim())}
   line("-------------------------------")
   val link=order.mapUrl?.takeIf{isMapUrl(it)}
   if(link!=null) {
    raw(27,97,1);line("KURYE KONUMU")
    val qr=qrBitmap(link)
    // ESC/POS raster image GS v 0; 384 dots across on typical 58 mm heads.
    val width=qr.width;val height=qr.height;val rowBytes=(width+7)/8
    raw(29,118,48,0,rowBytes and 255,rowBytes shr 8,height and 255,height shr 8)
    for(y in 0 until height) for(xb in 0 until rowBytes) {
     var b=0
     for(bit in 0..7) {val x=xb*8+bit;if(x<width && qr.getPixel(x,y)==android.graphics.Color.BLACK)b=b or (128 shr bit)}
     bytes.write(b)
    }
    line("Haritayi acmak icin okut")
   } else {line("Konum QR: Dogrulanmis baglanti yok")}
   line("");line("");line("")
   output.write(bytes.toByteArray());output.flush()
  } finally {try{socket.close()}catch(_:Exception){}}
 }
 fun isMapUrl(url:String):Boolean = try {
  val u=java.net.URI(url.trim())
  u.scheme=="https" && (u.host?.lowercase() in setOf("maps.google.com","www.google.com","google.com","www.google.com.tr","maps.app.goo.gl","www.openstreetmap.org","openstreetmap.org"))
 } catch(_:Exception){false}
 private fun qrBitmap(content:String):Bitmap {
  val size=256
  val matrix:BitMatrix=MultiFormatWriter().encode(content,BarcodeFormat.QR_CODE,size,size)
  val bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888)
  for(y in 0 until size)for(x in 0 until size)bitmap.setPixel(x,y,if(matrix[x,y])android.graphics.Color.BLACK else android.graphics.Color.WHITE)
  return bitmap
 }
}
