package com.sanggi.health;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.net.Uri;
import android.provider.CalendarContract;
import android.util.Base64;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;
import java.util.Calendar;
import java.util.TimeZone;

/** 폰 캘린더(삼성 캘린더 등에 표시) · 사진 글자 인식(ML Kit, 폰 안에서 처리) */
@CapacitorPlugin(
    name = "Sanggi",
    permissions = { @Permission(alias = "calendar", strings = { Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR }) }
)
public class SanggiPlugin extends Plugin {

    // ───────── 캘린더 ─────────
    @PluginMethod
    public void calendars(PluginCall call) {
        if (getPermissionState("calendar") != PermissionState.GRANTED) {
            requestPermissionForAlias("calendar", call, "calendarPermCallback");
            return;
        }
        listCalendars(call);
    }

    @PermissionCallback
    private void calendarPermCallback(PluginCall call) {
        if (getPermissionState("calendar") == PermissionState.GRANTED) listCalendars(call);
        else {
            JSObject r = new JSObject();
            r.put("granted", false);
            r.put("list", new JSArray());
            call.resolve(r);
        }
    }

    private void listCalendars(PluginCall call) {
        JSArray arr = new JSArray();
        String[] proj = {
            CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.CALENDAR_COLOR
        };
        String sel = CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + ">=" + CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR;
        try (Cursor c = getContext().getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, proj, sel, null, null)) {
            while (c != null && c.moveToNext()) {
                JSObject o = new JSObject();
                o.put("id", String.valueOf(c.getLong(0)));
                o.put("name", c.getString(1));
                o.put("account", c.getString(2));
                o.put("color", c.getInt(3));
                arr.put(o);
            }
        } catch (Exception e) {
            call.reject("캘린더를 읽지 못했어요");
            return;
        }
        JSObject r = new JSObject();
        r.put("granted", true);
        r.put("list", arr);
        call.resolve(r);
    }

    /** 하루 종일 일정 추가. date = yyyy-mm-dd */
    @PluginMethod
    public void insertEvent(PluginCall call) {
        if (getPermissionState("calendar") != PermissionState.GRANTED) { call.reject("캘린더 권한이 없어요"); return; }
        try {
            String[] d = call.getString("date", "").split("-");
            Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            cal.clear();
            cal.set(Integer.parseInt(d[0]), Integer.parseInt(d[1]) - 1, Integer.parseInt(d[2]), 0, 0, 0);
            long start = cal.getTimeInMillis();
            ContentValues v = new ContentValues();
            v.put(CalendarContract.Events.CALENDAR_ID, Long.parseLong(call.getString("calendarId", "0")));
            v.put(CalendarContract.Events.TITLE, call.getString("title", "치팅데이"));
            v.put(CalendarContract.Events.DESCRIPTION, call.getString("description", ""));
            v.put(CalendarContract.Events.DTSTART, start);
            v.put(CalendarContract.Events.DTEND, start + 86_400_000L);
            v.put(CalendarContract.Events.ALL_DAY, 1);
            v.put(CalendarContract.Events.EVENT_TIMEZONE, "UTC");
            Uri u = getContext().getContentResolver().insert(CalendarContract.Events.CONTENT_URI, v);
            JSObject r = new JSObject();
            r.put("eventId", u != null ? u.getLastPathSegment() : "");
            call.resolve(r);
        } catch (Exception e) {
            call.reject("일정을 넣지 못했어요");
        }
    }

    @PluginMethod
    public void deleteEvent(PluginCall call) {
        try {
            ContentResolver cr = getContext().getContentResolver();
            Uri u = Uri.withAppendedPath(CalendarContract.Events.CONTENT_URI, call.getString("eventId", "0"));
            cr.delete(u, null, null);
        } catch (Exception ignored) { }
        call.resolve();
    }

    // ───────── 사진 글자 인식 ─────────
    private TextRecognizer recognizer;

    @PluginMethod
    public void ocr(PluginCall call) {
        Bitmap bmp;
        try {
            byte[] bytes = Base64.decode(call.getString("image", ""), Base64.DEFAULT);
            bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) { bmp = null; }
        if (bmp == null) { call.reject("사진을 열지 못했어요"); return; }
        if (recognizer == null) recognizer = TextRecognition.getClient(new KoreanTextRecognizerOptions.Builder().build());
        recognizer.process(InputImage.fromBitmap(bmp, 0))
            .addOnSuccessListener(text -> {
                JSArray lines = new JSArray();
                for (Text.TextBlock b : text.getTextBlocks()) {
                    for (Text.Line l : b.getLines()) {
                        Rect lb = l.getBoundingBox();
                        if (lb == null) continue;
                        JSArray words = new JSArray();
                        for (Text.Element e : l.getElements()) {
                            Rect eb = e.getBoundingBox();
                            if (eb == null) continue;
                            JSObject w = new JSObject();
                            w.put("text", e.getText());
                            w.put("box", box(eb));
                            words.put(w);
                        }
                        JSObject o = new JSObject();
                        o.put("text", l.getText());
                        o.put("box", box(lb));
                        o.put("words", words);
                        lines.put(o);
                    }
                }
                JSObject r = new JSObject();
                r.put("lines", lines);
                call.resolve(r);
            })
            .addOnFailureListener(e -> call.reject("글자를 읽지 못했어요"));
    }

    private static JSObject box(Rect r) {
        JSObject o = new JSObject();
        o.put("l", r.left); o.put("t", r.top); o.put("r", r.right); o.put("b", r.bottom);
        return o;
    }
}
