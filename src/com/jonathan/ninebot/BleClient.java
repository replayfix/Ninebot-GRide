package com.jonathan.ninebot;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.os.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
public final class BleClient {
 interface Listener {void update(JSONObject state);}
 final Context context; final Listener listener;
 final JSONObject state=new JSONObject(), values=new JSONObject(), stamps=new JSONObject();
 final BlockingQueue<byte[]> packets=new LinkedBlockingQueue<>(100);
 final BlockingQueue<Integer> writes=new LinkedBlockingQueue<>();
 volatile boolean stopped=true,linked=false,ready=false,confirmed=false;
 BluetoothGatt gatt; BluetoothGattCharacteristic rx; Crypto crypto;
 byte[] key,buffer=new byte[0]; String address,name; long lastSpeedTime=0; double lastSpeed=0,distance=0;
 CountDownLatch connection,descriptor; int connectionStatus=0;
 BleClient(Context c,Listener l){context=c;listener=l;put(state,"values",values);put(state,"stamps",stamps);}
 static void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception ignored){}}
 synchronized void status(String s){put(state,"status",s);put(state,"connected",linked);put(state,"sessionReady",ready);put(state,"active",!stopped);listener.update(state);}
 void start(String a){if(!stopped)return;address=a;stopped=false;new Thread(this::run,"G2-BLE").start();}
 void stop(){stopped=true;linked=false;ready=false;if(gatt!=null){try{gatt.disconnect();gatt.close();}catch(Exception ignored){}}status("Desconectado · datos anteriores");}
 void run(){int attempts=0;while(!stopped){try{connect();poll();attempts=0;}catch(Exception e){ready=false;linked=false;lastSpeedTime=0;status("Sin datos: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));if(stopped)break;if(++attempts>3){stopped=true;status("No se pudo reconectar. Enciende el scooter y conecta de nuevo.");break;}status("Reconectando "+attempts+"/3…");try{Thread.sleep(2500);}catch(Exception ignored){}}finally{if(gatt!=null){try{gatt.close();}catch(Exception ignored){}}}}}
 final BluetoothGattCallback callback=new BluetoothGattCallback(){
  public void onConnectionStateChange(BluetoothGatt g,int status,int newState){connectionStatus=status;if(newState==BluetoothProfile.STATE_CONNECTED){linked=true;g.discoverServices();}else{linked=false;if(connection!=null)connection.countDown();}}
  public void onServicesDiscovered(BluetoothGatt g,int status){connectionStatus=status;connection.countDown();}
  public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){connectionStatus=status;descriptor.countDown();}
  public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int status){writes.offer(status);}
  public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){receive(c.getValue());}
  public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){receive(value);}
 };
 void connect() throws Exception {
  BluetoothManager manager=(BluetoothManager)context.getSystemService(Context.BLUETOOTH_SERVICE);BluetoothAdapter adapter=manager.getAdapter();if(adapter==null||!adapter.isEnabled())throw new Exception("Activa Bluetooth");
  status("Buscando tu scooter…");BluetoothLeScanner scanner=adapter.getBluetoothLeScanner();CountDownLatch found=new CountDownLatch(1);final BluetoothDevice[] device={null};
  ScanCallback scan=new ScanCallback(){public void onScanResult(int type,ScanResult r){if(r.getDevice().getAddress().equalsIgnoreCase(address)){device[0]=r.getDevice();if(r.getScanRecord()!=null)name=r.getScanRecord().getDeviceName();found.countDown();}}public void onScanFailed(int error){found.countDown();}};
  try{scanner.startScan(Collections.singletonList(new ScanFilter.Builder().setDeviceAddress(address).build()),new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scan);found.await(15,TimeUnit.SECONDS);}finally{scanner.stopScan(scan);}
  if(stopped)throw new Exception("Detenido");if(device[0]==null)throw new Exception("Scooter no detectado");if(name==null)name=device[0].getName();if(name==null)throw new Exception("No se recibió el nombre BLE");
  put(state,"name",name);connection=new CountDownLatch(1);connectionStatus=0;gatt=device[0].connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_LE);
  if(!connection.await(20,TimeUnit.SECONDS)||!linked||connectionStatus!=0)throw new Exception("Conexión GATT fallida: "+connectionStatus);
  BluetoothGattService service=gatt.getService(UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e"));if(service==null)throw new Exception("Servicio del G2 no disponible");
  rx=service.getCharacteristic(UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e"));BluetoothGattCharacteristic tx=service.getCharacteristic(UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e"));
  descriptor=new CountDownLatch(1);gatt.setCharacteristicNotification(tx,true);BluetoothGattDescriptor cccd=tx.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"));cccd.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);if(!gatt.writeDescriptor(cccd)||!descriptor.await(8,TimeUnit.SECONDS)||connectionStatus!=0)throw new Exception("No se pudieron activar notificaciones");
  synchronized(this){crypto=new Crypto(name);buffer=new byte[0];confirmed=false;}packets.clear();Thread.sleep(300);
  byte[] init=request(0x21,0x5b,0,new byte[0],5000);if(init.length<24)throw new Exception("INIT no compatible");byte[] serial=Arrays.copyOfRange(init,23,init.length);
  synchronized(this){crypto.setBle(Arrays.copyOfRange(init,7,23));crypto.counter=Math.max(1,crypto.counter);}
  if(key!=null){synchronized(this){crypto.setApp(key);}byte[] pair=request(0x21,0x5d,0,serial,5000);if((pair[6]&255)!=1)throw new Exception("Clave de sesión no aceptada");}
  else {key=new byte[16];new java.security.SecureRandom().nextBytes(key);status("Pulsa brevemente el botón del scooter para emparejar");long deadline=SystemClock.elapsedRealtime()+30000;
   while(!stopped&&!confirmed&&SystemClock.elapsedRealtime()<deadline){try{request(0x21,0x5c,0,key,1200);}catch(TimeoutException ignored){}for(int i=0;i<5&&!confirmed&&!stopped;i++)Thread.sleep(100);}
   if(!confirmed){key=null;throw new Exception("Botón no confirmado");}byte[] pair=request(0x21,0x5d,0,serial,5000);if((pair[6]&255)!=1)throw new Exception("Autenticación no confirmada");
  }
  read(0x21,0x4d,2);ready=true;status("Conectado · telemetría en vivo");
 }
 synchronized void receive(byte[] fragment){if(crypto==null||fragment==null)return;byte[] merged=Arrays.copyOf(buffer,buffer.length+fragment.length);System.arraycopy(fragment,0,merged,buffer.length,fragment.length);buffer=merged;
  while(buffer.length>=3){if((buffer[0]&255)!=0x5a||(buffer[1]&255)!=0xa5){buffer=Arrays.copyOfRange(buffer,1,buffer.length);continue;}int length=(buffer[2]&255)+13;if(length>152){buffer=Arrays.copyOfRange(buffer,1,buffer.length);continue;}if(buffer.length<length)return;byte[] wire=Arrays.copyOf(buffer,length);buffer=Arrays.copyOfRange(buffer,length,buffer.length);byte[] plain=crypto.decrypt(wire);if(plain==null||plain.length!=(plain[2]&255)+7)continue;
   if(key!=null&&!confirmed&&(plain[3]&255)==0x21&&(plain[4]&255)==0x3e&&(plain[5]&255)==0x5c&&(plain[6]&255)==1){crypto.setApp(key);confirmed=true;}
   packets.offer(plain);
  }
 }
 byte[] request(int board,int command,int index,byte[] data,long timeout) throws Exception {
  if(stopped||!linked)throw new Exception("Sin conexión");if(command!=1&&command!=0x5b&&command!=0x5c&&command!=0x5d)throw new Exception("Comando no permitido");packets.clear();byte[] plain=new byte[data.length+7];plain[0]=0x5a;plain[1]=(byte)0xa5;plain[2]=(byte)data.length;plain[3]=0x3e;plain[4]=(byte)board;plain[5]=(byte)command;plain[6]=(byte)index;System.arraycopy(data,0,plain,7,data.length);byte[] wire;synchronized(this){wire=crypto.encrypt(plain);}
  for(int off=0;off<wire.length;off+=20){writes.clear();rx.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);rx.setValue(Arrays.copyOfRange(wire,off,Math.min(off+20,wire.length)));if(!gatt.writeCharacteristic(rx))throw new Exception("GATT ocupado");Integer result=writes.poll(4,TimeUnit.SECONDS);if(result==null||result!=0)throw new Exception("Fallo de envío GATT");}
  long end=SystemClock.elapsedRealtime()+timeout;while(!stopped&&linked){long remaining=end-SystemClock.elapsedRealtime();if(remaining<=0)break;byte[] p=packets.poll(Math.min(remaining,300),TimeUnit.MILLISECONDS);if(p!=null&&(p[3]&255)==board&&(p[4]&255)==0x3e&&(p[5]&255)==(command==1?4:command)&&(command!=1||(p[6]&255)==index))return p;}throw new TimeoutException("Sin respuesta "+Integer.toHexString(command)+"/"+Integer.toHexString(index));
 }
 byte[] read(int board,int reg,int length) throws Exception{byte[] data=new byte[length];for(int off=0;off<length;off+=2){byte[] p=request(board,1,reg+off/2,new byte[]{2},1800);if(p.length!=9)throw new Exception("Longitud de registro inesperada");data[off]=p[7];data[off+1]=p[8];}return data;}
 void value(String id,int board,int reg,int length,String type) throws Exception{try{byte[] raw=read(board,reg,length);long n=0;for(int i=0;i<raw.length;i++)n|=(long)(raw[i]&255)<<(i*8);Object v=n;if(type.equals("speed")){double speed=(short)n/10.0;if(Math.abs(speed)>100)throw new Exception("Velocidad fuera de rango");long now=SystemClock.elapsedRealtime();if(lastSpeedTime>0&&now-lastSpeedTime<=5000)distance+=(Math.abs(speed)+Math.abs(lastSpeed))/2*(now-lastSpeedTime)/3600000.0;lastSpeedTime=now;lastSpeed=speed;v=speed;put(values,"session",distance);put(stamps,"session",System.currentTimeMillis());}else if(type.equals("percent")){if(n>100)throw new Exception("Porcentaje no compatible");}else if(type.equals("cent"))v=n/100.0;else if(type.equals("current"))v=(short)n/100.0;else if(type.equals("temp"))v=n/10.0;else if(type.equals("temps"))v=((raw[0]&255)-20)+" / "+((raw[1]&255)-20);else if(type.equals("km"))v=n/1000.0;else if(type.equals("fw"))v=(n>>8)+"."+((n>>4)&15)+"."+(n&15);
   synchronized(this){put(values,id,v);put(stamps,id,System.currentTimeMillis());put(state,"lastUpdate",System.currentTimeMillis());listener.update(state);}
  }catch(TimeoutException e){synchronized(this){put(values,id,JSONObject.NULL);listener.update(state);}}
 }
 void poll() throws Exception{int cycle=0;int empty=0;while(!stopped&&linked){long start=SystemClock.elapsedRealtime();long before=state.optLong("lastUpdate");
  value("speed",0x20,0x26,2,"speed");value("rideModeRaw",0x20,0x75,2,"raw");value("battery",0x22,0x32,2,"percent");value("voltage",0x22,0x34,2,"cent");value("current",0x22,0x33,2,"current");
  if(cycle%5==0){value("range",0x20,0x24,2,"cent");value("rangePredicted",0x20,0x25,2,"cent");value("controllerBattery",0x20,0x22,2,"percent");value("temperature",0x20,0x3e,2,"temp");value("batteryTemps",0x22,0x35,2,"temps");value("odometer",0x20,0x29,4,"km");value("trip",0x20,0xb7,2,"cent");value("capacity",0x22,0x31,2,"raw");value("error",0x20,0x1b,2,"raw");}
  if(cycle==0){value("esc",0x20,0x1a,2,"fw");value("ble",0x20,0x68,2,"fw");value("designCapacity",0x22,0x18,2,"raw");}
  empty=state.optLong("lastUpdate")==before?empty+1:0;if(empty>=2)throw new Exception("Sin lecturas válidas");cycle++;long wait=1000-(SystemClock.elapsedRealtime()-start);if(wait>0)Thread.sleep(wait);
 }if(!stopped)throw new Exception("Se perdió el enlace Bluetooth");}
}
