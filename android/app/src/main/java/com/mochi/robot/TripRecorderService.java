package com.mochi.robot;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.IBinder;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class TripRecorderService extends Service implements LocationListener {
    public static final String ACTION_START="com.mochi.robot.trip.START";
    public static final String ACTION_STOP="com.mochi.robot.trip.STOP";
    public static final String EXTRA_TITLE="trip_title";
    private static final String CHANNEL_ID="mochi_trip_recording";
    private static final int NOTIFICATION_ID=7301;
    private LocationManager locationManager;
    private BufferedWriter writer;
    private File partialFile,finalFile;
    private String tripTitle="Perjalanan Mochi";
    private Location lastLocation;
    private int pointCount;
    private boolean finished;
    private long startedAt;

    @Override public void onCreate(){super.onCreate();createNotificationChannel();}

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?ACTION_START:intent.getAction();
        if(ACTION_STOP.equals(action)){
            finishRecording();stopForeground(true);stopSelf();return START_NOT_STICKY;
        }
        if(writer==null){
            String requested=intent==null?null:intent.getStringExtra(EXTRA_TITLE);
            if(requested!=null&&!requested.trim().isEmpty())tripTitle=requested.trim();
            beginRecording();
        }
        return START_STICKY;
    }

    private void beginRecording(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED
                &&checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            stopSelf();return;
        }
        startedAt=System.currentTimeMillis();
        if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION_ID,buildNotification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        else startForeground(NOTIFICATION_ID,buildNotification());
        try{
            File directory=new File(getFilesDir(),"trips");
            if(!directory.exists()&&!directory.mkdirs())throw new IllegalStateException("Folder riwayat tidak dapat dibuat.");
            String base="trip_"+startedAt;
            partialFile=new File(directory,base+".gpx.part");finalFile=new File(directory,base+".gpx");
            writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(partialFile),StandardCharsets.UTF_8));
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write("<gpx version=\"1.1\" creator=\"Mochi Buddy\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n");
            writer.write("<metadata><name>"+xmlEscape(tripTitle)+"</name><time>"+isoTime(startedAt)+"</time></metadata>\n");
            writer.write("<trk><name>"+xmlEscape(tripTitle)+"</name><trkseg>\n");writer.flush();
            locationManager=(LocationManager)getSystemService(LOCATION_SERVICE);
            if(locationManager==null)throw new IllegalStateException("Layanan lokasi tidak tersedia.");
            String provider=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED
                    ?LocationManager.GPS_PROVIDER:LocationManager.NETWORK_PROVIDER;
            if(!locationManager.isProviderEnabled(provider)){
                if(provider.equals(LocationManager.GPS_PROVIDER)&&locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                    provider=LocationManager.NETWORK_PROVIDER;
                else throw new IllegalStateException("GPS/lokasi belum aktif. Aktifkan lokasi lalu mulai perjalanan lagi.");
            }
            locationManager.requestLocationUpdates(provider,2000L,3f,this);
            getSharedPreferences("mochi_control",MODE_PRIVATE).edit().putBoolean("trip_recording",true).apply();
        }catch(Exception e){finishRecording();stopForeground(true);stopSelf();}
    }

    @Override public void onLocationChanged(Location location){
        if(writer==null||finished||location==null)return;
        if(location.hasAccuracy()&&location.getAccuracy()>60f)return;
        double lat=location.getLatitude(),lon=location.getLongitude();
        if(lat< -90||lat>90||lon< -180||lon>180)return;
        if(lastLocation!=null){
            float[] distance=new float[1];
            Location.distanceBetween(lastLocation.getLatitude(),lastLocation.getLongitude(),lat,lon,distance);
            if(distance[0]<1.5f)return;
        }
        try{
            writer.write("<trkpt lat=\""+String.format(Locale.US,"%.7f",lat)+"\" lon=\""+
                    String.format(Locale.US,"%.7f",lon)+"\"><time>"+
                    isoTime(location.getTime()>0?location.getTime():System.currentTimeMillis())+"</time></trkpt>\n");
            pointCount++;lastLocation=new Location(location);
            if(pointCount%5==0)writer.flush();
        }catch(Exception e){finishRecording();stopSelf();}
    }

    @Override public void onProviderDisabled(String provider){}
    @Override public void onProviderEnabled(String provider){}
    @Override public void onStatusChanged(String provider,int status,android.os.Bundle extras){}

    private Notification buildNotification(){
        Intent stopIntent=new Intent(this,TripRecorderService.class);stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending=PendingIntent.getService(this,7302,stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL_ID):new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("MOBOT • Merekam perjalanan")
                .setContentText(tripTitle+" — ketuk Selesai untuk menyimpan GPX")
                .setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Selesai",stopPending).build());
        return builder.build();
    }

    private void createNotificationChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel channel=new NotificationChannel(CHANNEL_ID,"Perekaman perjalanan Mochi",NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Menunjukkan ketika MOBOT merekam jalur GPS.");channel.setSound(null,null);
            NotificationManager manager=getSystemService(NotificationManager.class);
            if(manager!=null)manager.createNotificationChannel(channel);
        }
    }

    private void finishRecording(){
        if(finished)return;finished=true;
        if(locationManager!=null)try{locationManager.removeUpdates(this);}catch(SecurityException ignored){}
        if(writer!=null){
            try{writer.write("</trkseg></trk></gpx>\n");writer.flush();writer.close();}catch(Exception ignored){}
            writer=null;
        }
        if(partialFile!=null&&partialFile.exists()){
            if(pointCount>=2&&finalFile!=null){
                if(!partialFile.renameTo(finalFile))copyFile(partialFile,finalFile);
                if(finalFile.exists())finalFile.setLastModified(System.currentTimeMillis());
            }else partialFile.delete();
        }
        getSharedPreferences("mochi_control",MODE_PRIVATE).edit()
                .putBoolean("trip_recording",false).putLong("trip_last_finished_at",System.currentTimeMillis()).apply();
    }

    private static void copyFile(File source,File destination){
        try(FileInputStream input=new FileInputStream(source);FileOutputStream output=new FileOutputStream(destination)){
            byte[] buffer=new byte[8192];int count;
            while((count=input.read(buffer))!=-1)output.write(buffer,0,count);
            output.flush();source.delete();
        }catch(Exception ignored){}
    }

    private static String isoTime(long time){
        SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));return format.format(new Date(time));
    }
    private static String xmlEscape(String input){
        return input.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("\"","&quot;").replace("'","&apos;");
    }
    @Override public void onDestroy(){finishRecording();super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
