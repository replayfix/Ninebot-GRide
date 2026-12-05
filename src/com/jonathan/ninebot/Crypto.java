package com.jonathan.ninebot;
// AGPL-3.0-or-later. Port of miauth NbCrypto; see NOTICE.
import java.util.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
public final class Crypto {
 static final byte[] FW=hex("97CFB802844143DE56002B3B34780A5D");
 byte[] name,key,ble; int counter;
 Crypto(String name){this.name=name.getBytes(java.nio.charset.StandardCharsets.US_ASCII);key=derive(this.name,FW);}
 static byte[] hex(String s){byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
 static byte[] derive(byte[] a,byte[] b){try{byte[] x=new byte[32];System.arraycopy(a,0,x,0,Math.min(a.length,16));System.arraycopy(b,0,x,16,Math.min(b.length,16));return Arrays.copyOf(MessageDigest.getInstance("SHA-1").digest(x),16);}catch(Exception e){throw new RuntimeException(e);}}
 void setBle(byte[] b){ble=b;key=derive(name,b);}
 void setApp(byte[] b){key=derive(b,ble);}
 byte[] aes(byte[] x){try{Cipher c=Cipher.getInstance("AES/ECB/NoPadding");c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"));return c.doFinal(x);}catch(Exception e){throw new RuntimeException(e);}}
 byte[] nonce(){byte[] n=new byte[16];n[0]=1;n[1]=(byte)(counter>>>24);n[2]=(byte)(counter>>>16);n[3]=(byte)(counter>>>8);n[4]=(byte)counter;System.arraycopy(ble,0,n,5,8);return n;}
 static byte[] xor(byte[] a,byte[] b,int length){byte[] x=new byte[length];for(int i=0;i<length;i++)x[i]=(byte)(a[i]^b[i]);return x;}
 byte[] crypt(byte[] data,byte[] n){byte[] out=new byte[data.length];for(int off=0;off<data.length;off+=16){byte[] stream;if(n==null)stream=aes(FW);else{n[15]++;stream=aes(n);}for(int i=0;i<Math.min(16,data.length-off);i++)out[off+i]=(byte)(data[off+i]^stream[i]);}return out;}
 byte[] crc(byte[] data){int sum=0;for(byte b:data)sum+=b&255;sum=~sum;return new byte[]{(byte)sum,(byte)(sum>>>8)};}
 byte[] mac(byte[] plain){byte[] n=nonce();n[0]=0x59;n[15]=(byte)(plain.length-3);byte[] state=aes(n);byte[] block=new byte[16];System.arraycopy(plain,0,block,0,3);state=aes(xor(block,state,16));for(int off=3;off<plain.length;off+=16){block=new byte[16];System.arraycopy(plain,off,block,0,Math.min(16,plain.length-off));state=aes(xor(block,state,16));}n[0]=1;n[15]=0;return xor(aes(n),state,4);}
 byte[] encrypt(byte[] plain){boolean first=counter==0||ble==null;if(!first)counter++;byte[] out=new byte[plain.length+6];System.arraycopy(plain,0,out,0,3);byte[] payload=Arrays.copyOfRange(plain,3,plain.length);byte[] enc=crypt(payload,first?null:nonce());System.arraycopy(enc,0,out,3,enc.length);if(first){byte[] c=crc(payload);out[out.length-4]=c[0];out[out.length-3]=c[1];}else{System.arraycopy(mac(plain),0,out,plain.length,4);out[out.length-2]=(byte)(counter>>>8);out[out.length-1]=(byte)counter;}return out;}
 byte[] decrypt(byte[] wire){int old=counter;counter=((wire[wire.length-2]&255)<<8)|(wire[wire.length-1]&255);boolean first=counter==0||ble==null;byte[] plain=new byte[wire.length-6];System.arraycopy(wire,0,plain,0,3);byte[] dec=crypt(Arrays.copyOfRange(wire,3,wire.length-6),first?null:nonce());System.arraycopy(dec,0,plain,3,dec.length);byte[] expected=first?crc(dec):mac(plain);byte[] actual=first?Arrays.copyOfRange(wire,wire.length-4,wire.length-2):Arrays.copyOfRange(wire,wire.length-6,wire.length-2);if(!MessageDigest.isEqual(expected,actual)){counter=old;return null;}return plain;}
}
