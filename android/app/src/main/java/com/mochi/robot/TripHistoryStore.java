package com.mochi.robot;

import android.content.Context;
import android.location.Location;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public final class TripHistoryStore {
    public static final long RETENTION_MS = 30L * 24L * 60L * 60L * 1000L;

    private TripHistoryStore() { }

    public static final class Trip {
        public final File file;
        public final String title;
        public final long startedAt;
        public final long finishedAt;
        public final double distanceMeters;
        public final int pointCount;

        Trip(File file, String title, long startedAt, long finishedAt,
             double distanceMeters, int pointCount) {
            this.file = file;
            this.title = title;
            this.startedAt = startedAt;
            this.finishedAt = finishedAt;
            this.distanceMeters = distanceMeters;
            this.pointCount = pointCount;
        }
    }

    public static List<Trip> list(Context context) {
        File directory = new File(context.getFilesDir(), "trips");
        if (!directory.exists() && !directory.mkdirs()) return Collections.emptyList();
        purgeExpired(directory);
        File[] files = directory.listFiles((dir, name) -> name.endsWith(".gpx"));
        if (files == null || files.length == 0) return Collections.emptyList();
        List<Trip> trips = new ArrayList<>();
        for (File file : files) {
            Trip trip = readTrip(file);
            if (trip != null) trips.add(trip);
        }
        Collections.sort(trips, (a,b) -> Long.compare(b.startedAt,a.startedAt));
        return trips;
    }

    private static void purgeExpired(File directory) {
        long now = System.currentTimeMillis();
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) {
            long age = now - file.lastModified();
            if ((file.getName().endsWith(".gpx") && age > RETENTION_MS)
                    || (file.getName().endsWith(".part") && age > 72L * 60L * 60L * 1000L)) file.delete();
        }
    }

    private static Trip readTrip(File file) {
        String title="Perjalanan Mochi";
        long startedAt=tripTimeFromFilename(file.getName());
        double distance=0.0,lastLat=Double.NaN,lastLon=Double.NaN;
        int points=0;
        float[] segment=new float[1];
        try(FileInputStream input=new FileInputStream(file)){
            XmlPullParser parser=Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);
            parser.setInput(input,"UTF-8");
            int event=parser.getEventType();
            while(event!=XmlPullParser.END_DOCUMENT){
                if(event==XmlPullParser.START_TAG){
                    String tag=parser.getName();
                    if("name".equals(tag)){
                        String candidate=parser.nextText();
                        if(candidate!=null&&!candidate.trim().isEmpty())title=candidate.trim();
                    }else if("time".equals(tag)){
                        String value=parser.nextText();
                        if(points==0&&value!=null){
                            long parsed=parseIsoTime(value);
                            if(parsed>0L)startedAt=parsed;
                        }
                    }else if("trkpt".equals(tag)){
                        String latText=parser.getAttributeValue(null,"lat");
                        String lonText=parser.getAttributeValue(null,"lon");
                        if(latText!=null&&lonText!=null){
                            double lat=Double.parseDouble(latText),lon=Double.parseDouble(lonText);
                            if(lat>=-90&&lat<=90&&lon>=-180&&lon<=180){
                                if(points>0&&!Double.isNaN(lastLat)){
                                    Location.distanceBetween(lastLat,lastLon,lat,lon,segment);
                                    distance+=segment[0];
                                }
                                lastLat=lat;lastLon=lon;points++;
                            }
                        }
                    }
                }
                event=parser.next();
            }
        }catch(Exception ignored){return null;}
        if(points<2)return null;
        return new Trip(file,title,startedAt,Math.max(startedAt,file.lastModified()),distance,points);
    }

    private static long tripTimeFromFilename(String name){
        try{
            int start=name.indexOf("trip_")+5,end=name.indexOf(".gpx",start);
            return Long.parseLong(name.substring(start,end));
        }catch(Exception ignored){return System.currentTimeMillis();}
    }

    private static long parseIsoTime(String value){
        try{
            SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date=format.parse(value);
            return date==null?0L:date.getTime();
        }catch(Exception ignored){return 0L;}
    }

    public static void deleteAll(Context context){
        File directory=new File(context.getFilesDir(),"trips");
        File[] files=directory.listFiles();
        if(files==null)return;
        for(File file:files)if(file.getName().endsWith(".gpx"))file.delete();
    }
}
