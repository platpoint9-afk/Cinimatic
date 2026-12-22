package com.cinematic.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.SurfaceTexture;
import android.media.MediaMetadataRetriever;
import android.media.audiofx.Equalizer;
import android.app.AlertDialog;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.content.ClipData;
import android.content.pm.PackageManager;
import android.view.ViewGroup;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.TextureView;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.MimeTypes;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.Brightness;
import androidx.media3.effect.Contrast;
import androidx.media3.common.Effect;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.common.model.DownloadConditions;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@UnstableApi
public class PlayerActivity extends Activity {
    private static final int PICK_VIDEO = 1101;
    private static final int PICK_SUBTITLE = 1102;
    private static final int SAVE_TRANSLATED_SUBTITLE = 1103;
    private String pendingTranslatedSrt = null;
    private PlayerView playerView;
    private ExoPlayer player;
    private TextView titleView, statusView;
    private Uri videoUri, subtitleUri;
    private String title = "CINEMATIC";
    private String titleId = "";
    private final java.util.ArrayList<Uri> capturedUris = new java.util.ArrayList<>();
    private final java.util.ArrayList<String> capturedDates = new java.util.ArrayList<>();
    private final java.util.ArrayList<String> capturedTimes = new java.util.ArrayList<>();
    private float[] speeds = new float[]{0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f};
    private int speedIndex = 1;
    private CinematicDatabase database;
    private VideoRecord currentRecord;
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private Equalizer equalizer;
    private boolean dialogueEnhanced = false;
    private int audioModeIndex = 0;
    private final String[] audioModes = new String[]{"Original", "Clear Dialogue", "Strong Dialogue", "Night Mode", "Cinema Audio"};
    private int gestureSkipSeconds = 10;
    private LinearLayout actionBar;
    private boolean cinemaMode = false;
    private GestureDetector gestureDetector;
    private final java.util.concurrent.ExecutorService sceneExecutor = Executors.newSingleThreadExecutor();
    private static final long SCENE_SAMPLE_MS = 30000L;
    private final Handler checkpointHandler = new Handler(Looper.getMainLooper());
    private final Runnable checkpointTask = new Runnable() { @Override public void run() { if (player != null && player.isPlaying()) saveRecord(false); checkpointHandler.postDelayed(this, 15000); } };

    @Override protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFF09080B);
        getWindow().setNavigationBarColor(0xFF09080B);
        setContentView(R.layout.activity_player);
        title = getIntent().getStringExtra("title");
        titleId = getIntent().getStringExtra("titleId");
        if (title == null || title.trim().isEmpty()) title = "CINEMATIC";
        if (titleId == null) titleId = "";
        playerView = findViewById(R.id.playerView);
        titleView = findViewById(R.id.playerTitle);
        statusView = findViewById(R.id.playerStatus);
        actionBar = findViewById(R.id.playerActions);
        titleView.setText("CINEMATIC  •  " + title);

        database = CinematicDatabase.get(this);
        gestureSkipSeconds=getPreferences(MODE_PRIVATE).getInt("gesture_skip",10);
        player = new ExoPlayer.Builder(this).build();
        // Initialize the GPU effect pipeline before the first prepare call.
        try { player.setVideoEffects(java.util.Collections.<Effect>emptyList()); } catch (Exception ignored) {}
        playerView.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_READY) statusView.setText("جاهز • " + player.getCurrentMediaItem().mediaMetadata.title);
                else if (state == Player.STATE_BUFFERING) statusView.setText("جارٍ التحميل…");
                else if (state == Player.STATE_ENDED && currentRecord != null) { currentRecord.completed = true; currentRecord.positionMs = Math.max(0, player.getDuration()); saveRecord(false); }
            }
            @Override public void onPlayerError(PlaybackException error) {
                statusView.setText("تعذّر تشغيل هذا الملف أو الترميز غير مدعوم على الجهاز.");
                Toast.makeText(PlayerActivity.this, "خطأ تشغيل: " + error.errorCodeName, Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.openVideo).setOnClickListener(v -> pick(PICK_VIDEO, "video/*"));
        findViewById(R.id.openSubtitle).setOnClickListener(v -> pick(PICK_SUBTITLE, "*/*"));
        findViewById(R.id.speedButton).setOnClickListener(v -> cycleSpeed((Button) v));
        findViewById(R.id.screenshotButton).setOnClickListener(v -> captureFrame());
        findViewById(R.id.contactSheetButton).setOnClickListener(v -> showContactSheet());
        findViewById(R.id.dialogueButton).setOnClickListener(v -> toggleDialogueEnhancer((Button) v));
        findViewById(R.id.resumeButton).setOnClickListener(v -> resumeOrRestart());
        findViewById(R.id.sceneFinderButton).setOnClickListener(v -> findSceneByText());
        findViewById(R.id.librarySearchButton).setOnClickListener(v -> searchLibrary());
        findViewById(R.id.cinemaModeButton).setOnClickListener(v -> toggleCinemaMode());
        findViewById(R.id.markIntroButton).setOnClickListener(v -> markIntroPoint());
        findViewById(R.id.skipIntroButton).setOnClickListener(v -> skipMarkedIntro());
        findViewById(R.id.markOutroButton).setOnClickListener(v -> markOutroPoint());
        findViewById(R.id.skipOutroButton).setOnClickListener(v -> skipMarkedOutro());
        findViewById(R.id.shareScreenshotButton).setOnClickListener(v -> shareLatestScreenshot());
        findViewById(R.id.videoEnhancerButton).setOnClickListener(v -> showVideoEnhancer());
        findViewById(R.id.gestureButton).setOnClickListener(v -> customizeGestures());
        findViewById(R.id.audioModesButton).setOnClickListener(v -> cycleAudioMode((Button)v));
        findViewById(R.id.translateSubtitleButton).setOnClickListener(v -> translateSubtitle());
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (player == null || player.getPlaybackState() == Player.STATE_IDLE) return false;
                long delta = e.getX() < playerView.getWidth()/2f ? -gestureSkipSeconds*1000L : gestureSkipSeconds*1000L;
                player.seekTo(Math.max(0, Math.min(player.getDuration(), player.getCurrentPosition()+delta)));
                statusView.setText(delta < 0 ? "رجوع 10 ثوانٍ" : "تقديم 10 ثوانٍ");
                return true;
            }
        });
        playerView.setOnTouchListener((v, event) -> { gestureDetector.onTouchEvent(event); return false; });
        statusView.setText("اختر فيديو من هاتفك لبدء التشغيل.");
        checkpointHandler.postDelayed(checkpointTask, 15000);
    }

    private void pick(int request, String mime) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        if (request == PICK_SUBTITLE) i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/*", "application/octet-stream", "application/x-subrip"});
        startActivityForResult(i, request);
    }

    @Override protected void onActivityResult(int request, int result, @Nullable Intent data) {
        super.onActivityResult(request, result, data);
        if (request == SAVE_TRANSLATED_SUBTITLE) {
            if (result == RESULT_OK && data != null && data.getData() != null && pendingTranslatedSrt != null) {
                try (OutputStream out=getContentResolver().openOutputStream(data.getData())) { if(out!=null) out.write(pendingTranslatedSrt.getBytes(java.nio.charset.StandardCharsets.UTF_8)); Toast.makeText(this,"تم حفظ ملف الترجمة",Toast.LENGTH_SHORT).show(); }
                catch(Exception e){Toast.makeText(this,"تعذر حفظ ملف الترجمة",Toast.LENGTH_SHORT).show();}
            }
            pendingTranslatedSrt=null; return;
        }
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
        if (request == PICK_VIDEO) {
            videoUri = uri;
            subtitleUri = null;
            playSelectedVideo();
        } else if (request == PICK_SUBTITLE) {
            if (videoUri == null) { Toast.makeText(this, "اختر الفيديو أولاً", Toast.LENGTH_SHORT).show(); return; }
            subtitleUri = uri;
            playSelectedVideo();
        }
    }

    private void playSelectedVideo() {
        if (videoUri == null) return;
        final Uri selectedVideo = videoUri; final Uri selectedSubtitle = subtitleUri;
        final String key = Integer.toHexString(selectedVideo.toString().hashCode());
        statusView.setText("جارٍ استعادة تقدم المشاهدة…");
        dbExecutor.execute(() -> {
            VideoRecord loaded = null;
            try { loaded = database.records().get(key); } catch (Exception ignored) {}
            final VideoRecord record = loaded == null ? new VideoRecord() : loaded;
            runOnUiThread(() -> {
                if (isFinishing() || !selectedVideo.equals(videoUri)) return;
                currentRecord = record; currentRecord.videoKey=key; currentRecord.uri=selectedVideo.toString(); currentRecord.title=title;
                Uri effectiveSubtitle = selectedSubtitle;
                if (effectiveSubtitle == null && currentRecord.subtitleUri != null && !currentRecord.subtitleUri.isEmpty()) {
                    try { effectiveSubtitle = Uri.parse(currentRecord.subtitleUri); } catch (Exception ignored) {}
                }
                subtitleUri = effectiveSubtitle;
                long resume = currentRecord.resumeExcluded ? 0L : currentRecord.positionMs;
                MediaItem.Builder item = new MediaItem.Builder().setUri(selectedVideo);
                if (effectiveSubtitle != null) {
                    String name = effectiveSubtitle.getLastPathSegment() == null ? "subtitle" : effectiveSubtitle.getLastPathSegment().toLowerCase(Locale.ROOT);
                    String mime = name.endsWith(".vtt") ? MimeTypes.TEXT_VTT : name.endsWith(".ssa") || name.endsWith(".ass") ? MimeTypes.TEXT_SSA : MimeTypes.APPLICATION_SUBRIP;
                    MediaItem.SubtitleConfiguration sub = new MediaItem.SubtitleConfiguration.Builder(effectiveSubtitle)
                            .setMimeType(mime).setLanguage("ar").setLabel("ترجمة خارجية").setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build();
                    item.setSubtitleConfigurations(java.util.Collections.singletonList(sub));
                    currentRecord.subtitleUri=effectiveSubtitle.toString();
                }
                try { player.setVideoEffects(effectsForPreset(currentRecord.videoPreset)); } catch (Exception ignored) {}
                player.setMediaItem(item.build()); player.prepare();
                if (resume > 0) player.seekTo(resume);
                player.setPlaybackParameters(new PlaybackParameters(currentRecord.speed > 0 ? currentRecord.speed : 1f));
                saveRecord(false); player.play();
                String episodeTag = detectEpisodeTag(selectedVideo.getLastPathSegment());
                statusView.setText("يتم تشغيل الملف" + (episodeTag.isEmpty() ? "" : " • " + episodeTag) + " • الترميزات المتاحة تعتمد على جهازك.");
            });
        });
    }

    private void cycleSpeed(Button button) {
        speedIndex = (speedIndex + 1) % speeds.length;
        float speed = speeds[speedIndex];
        player.setPlaybackParameters(new PlaybackParameters(speed));
        button.setText("السرعة " + speed + "×");
        if (currentRecord != null) { currentRecord.speed = speed; saveRecord(false); }
    }

    private void captureFrame() {
        if (player == null || player.getPlaybackState() == Player.STATE_IDLE) {
            Toast.makeText(this, "شغّل فيديو أولاً", Toast.LENGTH_SHORT).show(); return;
        }
        View surface = playerView.getVideoSurfaceView();
        if (!(surface instanceof TextureView)) {
            Toast.makeText(this, "التقاط الإطار غير متاح لهذا السطح", Toast.LENGTH_SHORT).show(); return;
        }
        Bitmap bitmap = ((TextureView) surface).getBitmap();
        if (bitmap == null) { Toast.makeText(this, "لم يظهر إطار فيديو بعد", Toast.LENGTH_SHORT).show(); return; }
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String cleanTitle = title.replaceAll("[^\\p{L}\\p{N}_-]", "_");
        String fileName = "CINEMATIC_" + cleanTitle + "_" + stamp + ".jpg";
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CINEMATIC/" + cleanTitle);
            Uri out = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (out == null) throw new Exception("MediaStore insert failed");
            OutputStream stream = getContentResolver().openOutputStream(out);
            if (stream == null) throw new Exception("Output stream unavailable");
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream);
            stream.close(); bitmap.recycle();
            capturedUris.add(out);
            capturedDates.add(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
            long pos = player.getCurrentPosition() / 1000L;
            capturedTimes.add(String.format(Locale.getDefault(), "%02d:%02d:%02d", pos / 3600, (pos % 3600) / 60, pos % 60));
            if (currentRecord != null) saveRecord(false);
            Toast.makeText(this, "حُفظت اللقطة وستظهر ضمن صور هذا المسلسل في CINEMATIC", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذّر حفظ اللقطة: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveRecord(boolean checkpoint) {
        if (currentRecord == null || player == null) return;
        currentRecord.positionMs = player.getCurrentPosition();
        currentRecord.durationMs = Math.max(0, player.getDuration());
        currentRecord.updatedAt = System.currentTimeMillis();
        // لا يُسجل الفيديو كمكتمل إلا عند وصول المشغل إلى STATE_ENDED.
        if (checkpoint) currentRecord.updatedAt = System.currentTimeMillis();
        VideoRecord copy = new VideoRecord();
        copy.videoKey=currentRecord.videoKey; copy.uri=currentRecord.uri; copy.title=currentRecord.title; copy.positionMs=currentRecord.positionMs; copy.durationMs=currentRecord.durationMs; copy.updatedAt=currentRecord.updatedAt; copy.completed=currentRecord.completed; copy.resumeExcluded=currentRecord.resumeExcluded; copy.speed=currentRecord.speed; copy.subtitleUri=currentRecord.subtitleUri; copy.audioMode=currentRecord.audioMode; copy.dialogueStrength=currentRecord.dialogueStrength; copy.videoPreset=currentRecord.videoPreset; copy.brightness=currentRecord.brightness; copy.contrast=currentRecord.contrast; copy.saturation=currentRecord.saturation; copy.introStartMs=currentRecord.introStartMs; copy.introEndMs=currentRecord.introEndMs; copy.outroStartMs=currentRecord.outroStartMs; copy.outroEndMs=currentRecord.outroEndMs;
        dbExecutor.execute(() -> { try { database.records().put(copy); } catch (Exception ignored) {} });
    }

    private void resumeOrRestart() {
        if (player == null || videoUri == null) return;
        long pos = currentRecord == null ? 0 : currentRecord.positionMs;
        new AlertDialog.Builder(this).setTitle("استكمال المشاهدة")
            .setMessage(pos > 0 ? "استكمال من " + (pos/60000) + " دقيقة، أو البدء من البداية؟" : "لا يوجد تقدم محفوظ لهذا الفيديو.")
            .setPositiveButton("استكمال", (d,w) -> player.seekTo(Math.max(0,pos)))
            .setNegativeButton("إعادة من البداية", (d,w) -> { player.seekTo(0); if(currentRecord!=null){currentRecord.completed=false;currentRecord.positionMs=0;saveRecord(false);} })
            .setNeutralButton("إغلاق", null).show();
    }

    private void translateSubtitle() {
        if(subtitleUri==null){Toast.makeText(this,"اختر ملف ترجمة أولاً",Toast.LENGTH_SHORT).show();return;}
        String subtitleName=subtitleUri.getLastPathSegment()==null?"":subtitleUri.getLastPathSegment().toLowerCase(Locale.ROOT);
        if(!subtitleName.endsWith(".srt")){Toast.makeText(this,"الترجمة الآلية تدعم ملفات SRT حالياً فقط",Toast.LENGTH_LONG).show();return;}
        String[] pairs={"English → العربية","العربية → English"};
        new AlertDialog.Builder(this).setTitle("ترجمة الترجمة محلياً").setItems(pairs,(d,which)->{
            final String source=which==0?TranslateLanguage.ENGLISH:TranslateLanguage.ARABIC;
            final String target=which==0?TranslateLanguage.ARABIC:TranslateLanguage.ENGLISH;
            statusView.setText("جارٍ تجهيز نموذج الترجمة… قد يحتاج تنزيله أول مرة.");
            sceneExecutor.execute(()->{
                Translator translator=Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build());
                try {
                    com.google.android.gms.tasks.Tasks.await(translator.downloadModelIfNeeded(new DownloadConditions.Builder().build()));
                    String raw;
                    try(java.io.InputStream in=getContentResolver().openInputStream(subtitleUri)){if(in==null)throw new Exception("Subtitle unavailable");java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;while((n=in.read(chunk))!=-1)buffer.write(chunk,0,n);raw=new String(buffer.toByteArray(),java.nio.charset.StandardCharsets.UTF_8);}
                    String[] blocks=raw.replace("\r\n","\n").split("\\n\\s*\\n"); StringBuilder output=new StringBuilder();
                    for(String block:blocks){String[] lines=block.split("\\n"); if(lines.length<2){output.append(block).append("\r\n\r\n");continue;}
                        output.append(lines[0]).append("\r\n"); int textStart=lines[1].contains("-->")?2:1;
                        if(textStart==2)output.append(lines[1]).append("\r\n");
                        StringBuilder cue=new StringBuilder(); for(int i=textStart;i<lines.length;i++){if(cue.length()>0)cue.append(' ');cue.append(lines[i]);}
                        String translated=cue.length()==0?"":com.google.android.gms.tasks.Tasks.await(translator.translate(cue.toString()));
                        output.append(translated).append("\r\n\r\n");
                    }
                    pendingTranslatedSrt=output.toString();
                    runOnUiThread(()->{statusView.setText("اكتملت الترجمة. اختر مكان حفظ SRT.");Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT);save.addCategory(Intent.CATEGORY_OPENABLE);save.setType("application/x-subrip");save.putExtra(Intent.EXTRA_TITLE,"CINEMATIC_translated.srt");startActivityForResult(save,SAVE_TRANSLATED_SUBTITLE);});
                } catch(Exception e){runOnUiThread(()->{statusView.setText("تعذرت ترجمة الملف. تحقق من اتصال الإنترنت لتنزيل النموذج أول مرة.");Toast.makeText(this,"فشلت الترجمة أو لم يتوفر نموذج اللغة",Toast.LENGTH_LONG).show();});}
                finally{translator.close();}
            });
        }).setNegativeButton("إلغاء",null).show();
    }

    private java.util.ArrayList<Effect> effectsForPreset(String preset) {
        java.util.ArrayList<Effect> effects=new java.util.ArrayList<>();
        if("Cinema".equalsIgnoreCase(preset)){effects.add(new Brightness(0.015f));effects.add(new Contrast(0.16f));}
        else if("Vivid".equalsIgnoreCase(preset)){effects.add(new Brightness(0.035f));effects.add(new Contrast(0.24f));}
        return effects;
    }

    private void showVideoEnhancer() {
        final String[] presets={"Original","Natural","Cinema","Vivid"};
        new AlertDialog.Builder(this).setTitle("تحسين الصورة • GPU").setItems(presets,(d,which)->{
            String preset=presets[which];
            java.util.ArrayList<Effect> effects=effectsForPreset(preset);
            try {
                player.setVideoEffects(effects);
                if(currentRecord!=null){currentRecord.videoPreset=preset;saveRecord(false);}
                Toast.makeText(this,"تم تطبيق: "+preset,Toast.LENGTH_SHORT).show();
            } catch(Exception e){Toast.makeText(this,"تأثيرات GPU غير متاحة لهذا الفيديو أو الجهاز",Toast.LENGTH_LONG).show();}
        }).setNegativeButton("إلغاء",null).show();
    }

    private void customizeGestures() {
        String[] choices={"5 ثوانٍ","10 ثوانٍ","15 ثانية","30 ثانية"};
        new AlertDialog.Builder(this).setTitle("مدة التقديم بالسحب المزدوج").setSingleChoiceItems(choices,gestureSkipSeconds==5?0:gestureSkipSeconds==10?1:gestureSkipSeconds==15?2:3,(d,w)->{gestureSkipSeconds=new int[]{5,10,15,30}[w];getPreferences(MODE_PRIVATE).edit().putInt("gesture_skip",gestureSkipSeconds).apply();d.dismiss();Toast.makeText(this,"تم حفظ الإيماءة",Toast.LENGTH_SHORT).show();}).setNegativeButton("إغلاق",null).show();
    }

    private void cycleAudioMode(Button button) {
        audioModeIndex=(audioModeIndex+1)%audioModes.length;
        String mode=audioModes[audioModeIndex];
        try {
            if(equalizer!=null){equalizer.release();equalizer=null;}
            if(!"Original".equals(mode)){
                int session=player.getAudioSessionId();
                if(session==C.AUDIO_SESSION_ID_UNSET)throw new Exception("No audio session");
                equalizer=new Equalizer(0,session); equalizer.setEnabled(true);
                short bands=equalizer.getNumberOfBands(); short[] range=equalizer.getBandLevelRange();
                for(short i=0;i<bands;i++){
                    int[] hz=equalizer.getBandFreqRange(i); int center=(hz[0]+hz[1])/2; short level=0;
                    if("Clear Dialogue".equals(mode)) level=(short)(center>=1000&&center<=4000?450:center<250?-200:-80);
                    else if("Strong Dialogue".equals(mode)) level=(short)(center>=800&&center<=5000?750:center<300?-450:-180);
                    else if("Night Mode".equals(mode)) level=(short)(center<250?250:center>5000?-250:150);
                    else if("Cinema Audio".equals(mode)) level=(short)(center<180?300:center>8000?180:80);
                    level=(short)Math.max(range[0],Math.min(range[1],level)); equalizer.setBandLevel(i,level);
                }
            }
            button.setText("الصوت: "+mode);
            if(currentRecord!=null){currentRecord.audioMode=mode;saveRecord(false);}
        } catch(Exception e){audioModeIndex=0;button.setText("الصوت: Original");Toast.makeText(this,"المعالجة الصوتية غير مدعومة على الجهاز",Toast.LENGTH_SHORT).show();}
    }

    private void toggleDialogueEnhancer(Button button) {
        if (player == null) return;
        try {
            if (equalizer != null) { equalizer.release(); equalizer = null; }
            dialogueEnhanced = !dialogueEnhanced;
            if (dialogueEnhanced) {
                int session = player.getAudioSessionId();
                if (session == C.AUDIO_SESSION_ID_UNSET) throw new Exception("Audio session unavailable");
                equalizer = new Equalizer(0, session); equalizer.setEnabled(true);
                short bands = equalizer.getNumberOfBands();
                for (short i=0;i<bands;i++) {
                    int[] range = equalizer.getBandFreqRange(i); int center=(range[0]+range[1])/2;
                    short level = (short)(center >= 1000 && center <= 4000 ? 450 : center < 250 ? -250 : -100);
                    level = (short)Math.max(equalizer.getBandLevelRange()[0], Math.min(equalizer.getBandLevelRange()[1], level));
                    equalizer.setBandLevel(i, level);
                }
                button.setText("وضوح الحوار: يعمل");
                if (currentRecord != null) currentRecord.audioMode="Clear Dialogue";
            } else { button.setText("وضوح الحوار"); if(currentRecord!=null) currentRecord.audioMode="Original"; }
            saveRecord(false);
        } catch (Exception e) { dialogueEnhanced=false; button.setText("وضوح الحوار غير مدعوم"); Toast.makeText(this,"معالجة الحوار غير مدعومة على هذا الجهاز",Toast.LENGTH_SHORT).show(); }
    }

    private void showContactSheet() {
        if (videoUri == null || player == null || player.getDuration() <= 0) { Toast.makeText(this,"افتح فيديو صالحاً أولاً",Toast.LENGTH_SHORT).show(); return; }
        long duration=player.getDuration();
        int count=(int)Math.min(60, Math.max(1, duration / 60000L + 1));
        ScrollView scroll=new ScrollView(this); GridLayout grid=new GridLayout(this); grid.setColumnCount(3); grid.setPadding(8,8,8,8); scroll.addView(grid);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("لوحة المشاهد • صور زمنية تقريبية").setView(scroll).setNegativeButton("إغلاق",null).create();
        dialog.show();
        Toast.makeText(this,"جارٍ استخراج الإطارات…",Toast.LENGTH_SHORT).show();
        dbExecutor.execute(() -> {
            MediaMetadataRetriever retriever=new MediaMetadataRetriever();
            try { retriever.setDataSource(this,videoUri);
                for(int i=0;i<count;i++){ final long at=Math.min(duration-1, (duration*i)/count); Bitmap bmp=retriever.getFrameAtTime(at*1000,MediaMetadataRetriever.OPTION_CLOSEST_SYNC); if(bmp==null) continue;
                    Bitmap thumb=Bitmap.createScaledBitmap(bmp,320,180,true); if(thumb!=bmp) bmp.recycle();
                    runOnUiThread(() -> { ImageView image=new ImageView(this); image.setImageBitmap(thumb); image.setScaleType(ImageView.ScaleType.CENTER_CROP); GridLayout.LayoutParams lp=new GridLayout.LayoutParams(); lp.width=getResources().getDisplayMetrics().widthPixels/3-20; lp.height=(getResources().getDisplayMetrics().widthPixels/3)*9/16; lp.setMargins(4,4,4,4); image.setLayoutParams(lp); image.setOnClickListener(v->{player.seekTo(at);dialog.dismiss();}); grid.addView(image); TextView time=new TextView(this); time.setText(String.format(Locale.getDefault(),"%02d:%02d",at/60000,(at/1000)%60)); time.setTextColor(0xFFFFFFFF); time.setGravity(Gravity.CENTER); grid.addView(time); });
                }
            } catch(Exception e){runOnUiThread(()->Toast.makeText(this,"تعذر استخراج اللوحة لهذا المصدر",Toast.LENGTH_LONG).show());} finally {try{retriever.release();}catch(Exception ignored){}}
        });
    }

    private void findSceneByText() {
        if (videoUri == null || player == null || player.getDuration() <= 0) { Toast.makeText(this,"افتح فيديو أولاً",Toast.LENGTH_SHORT).show(); return; }
        EditText input = new EditText(this); input.setSingleLine(true); input.setHint("اكتب كلمة ظاهرة في المشهد…");
        new AlertDialog.Builder(this).setTitle("البحث داخل المشاهد").setMessage("يفهرس هذا البحث النصوص الظاهرة داخل إطارات الفيديو محلياً. لا يتعرف حالياً على الأشخاص أو الأفعال بصرياً.").setView(input)
            .setPositiveButton("فهرسة وبحث",(d,w)-> indexAndSearch(input.getText().toString().trim())).setNegativeButton("إلغاء",null).show();
    }

    private void indexAndSearch(String query) {
        if (query.isEmpty()) return;
        final Uri source = videoUri; final long duration = player.getDuration();
        statusView.setText("جارٍ تحليل الإطارات محلياً…");
        sceneExecutor.execute(() -> {
            java.util.ArrayList<Long> hits = new java.util.ArrayList<>();
            // Search the selected subtitle file too, when available, and map matching cues to their real timestamps.
            if (subtitleUri != null) {
                try (java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(getContentResolver().openInputStream(subtitleUri), java.nio.charset.StandardCharsets.UTF_8))) {
                    String line; long cue=-1; String needle=query.toLowerCase(Locale.ROOT);
                    java.util.regex.Pattern timePattern=java.util.regex.Pattern.compile("(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{3})");
                    while((line=reader.readLine())!=null){
                        java.util.regex.Matcher m=timePattern.matcher(line);
                        if(m.find()){cue=((Long.parseLong(m.group(1))*3600+Long.parseLong(m.group(2))*60+Long.parseLong(m.group(3)))*1000)+Long.parseLong(m.group(4));}
                        else if(cue>=0 && line.toLowerCase(Locale.ROOT).contains(needle)){hits.add(cue);cue=-1;}
                    }
                } catch(Exception ignored) { }
            }
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            org.json.JSONArray sceneIndex = new org.json.JSONArray();
            java.io.File indexFile = new java.io.File(getFilesDir(), "scene_index_" + Integer.toHexString(source.toString().hashCode()) + ".json");
            boolean cached = false;
            try {
                if (indexFile.exists()) {
                    String cachedText = new String(java.nio.file.Files.readAllBytes(indexFile.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                    sceneIndex = new org.json.JSONArray(cachedText); cached = true;
                }
            } catch(Exception ignored) { sceneIndex = new org.json.JSONArray(); }
            try {
                if (!cached) {
                    retriever.setDataSource(this, source);
                    for (long at=0; at<duration; at+=SCENE_SAMPLE_MS) {
                        Bitmap frame = retriever.getFrameAtTime(at*1000L, MediaMetadataRetriever.OPTION_CLOSEST);
                        if (frame == null) continue;
                        try {
                            InputImage image = InputImage.fromBitmap(frame,0);
                            com.google.mlkit.vision.text.Text result = com.google.android.gms.tasks.Tasks.await(recognizer.process(image));
                            org.json.JSONObject entry = new org.json.JSONObject(); entry.put("time",at); entry.put("text",result.getText().toLowerCase(Locale.ROOT)); sceneIndex.put(entry);
                        } catch(Exception ignored) { } finally { frame.recycle(); }
                    }
                    try (java.io.FileOutputStream out=new java.io.FileOutputStream(indexFile)) { out.write(sceneIndex.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
                }
                String needle=query.toLowerCase(Locale.ROOT);
                for(int i=0;i<sceneIndex.length();i++){org.json.JSONObject entry=sceneIndex.optJSONObject(i);if(entry!=null && entry.optString("text").contains(needle))hits.add(entry.optLong("time"));}
            } catch(Exception e) { runOnUiThread(()->Toast.makeText(this,"تعذرت قراءة إطارات هذا الفيديو",Toast.LENGTH_LONG).show()); }
            finally { try{retriever.release();}catch(Exception ignored){} recognizer.close(); }
            java.util.Collections.sort(hits);
            java.util.ArrayList<Long> uniqueHits=new java.util.ArrayList<>();
            for(Long h:hits) if(uniqueHits.isEmpty() || Math.abs(h-uniqueHits.get(uniqueHits.size()-1))>5000) uniqueHits.add(h);
            hits=uniqueHits;
            final java.util.ArrayList<Long> finalHits=hits;
            runOnUiThread(() -> {
                if (finalHits.isEmpty()) { statusView.setText("لم يظهر النص المطلوب في الإطارات المفهرسة."); return; }
                String[] labels = new String[finalHits.size()];
                for(int i=0;i<finalHits.size();i++){long t=finalHits.get(i)/1000;labels[i]=String.format(Locale.getDefault(),"%02d:%02d:%02d",t/3600,(t%3600)/60,t%60);}
                new AlertDialog.Builder(this).setTitle("نتائج البحث • "+finalHits.size()).setItems(labels,(dlg,which)->player.seekTo(finalHits.get(which))).setNegativeButton("إغلاق",null).show();
                statusView.setText("اكتمل البحث المحلي بالنصوص الظاهرة.");
            });
        });
    }

    private void toggleCinemaMode() {
        cinemaMode = !cinemaMode;
        titleView.setVisibility(cinemaMode ? View.GONE : View.VISIBLE);
        actionBar.setVisibility(cinemaMode ? View.GONE : View.VISIBLE);
        statusView.setVisibility(cinemaMode ? View.GONE : View.VISIBLE);
        Toast.makeText(this, cinemaMode ? "وضع السينما" : "عرض الأدوات", Toast.LENGTH_SHORT).show();
    }

    private void markIntroPoint() {
        if (currentRecord == null || player == null) return;
        long now = player.getCurrentPosition();
        if (currentRecord.introStartMs < 0 || currentRecord.introEndMs >= 0) {
            currentRecord.introStartMs=now; currentRecord.introEndMs=-1;
            Toast.makeText(this,"تم تحديد بداية المقدمة. اضغط مجدداً عند نهايتها.",Toast.LENGTH_LONG).show();
        } else {
            currentRecord.introEndMs=now;
            Toast.makeText(this,"تم حفظ نهاية المقدمة.",Toast.LENGTH_SHORT).show();
        }
        saveRecord(false);
    }

    private void markOutroPoint() {
        if (currentRecord == null || player == null) return;
        long now=player.getCurrentPosition();
        if(currentRecord.outroStartMs<0 || currentRecord.outroEndMs>=0){currentRecord.outroStartMs=now;currentRecord.outroEndMs=-1;Toast.makeText(this,"تم تحديد بداية النهاية. اضغط عند نقطة التخطي.",Toast.LENGTH_LONG).show();}
        else {currentRecord.outroEndMs=now;Toast.makeText(this,"تم حفظ نقطة تخطي النهاية.",Toast.LENGTH_SHORT).show();}
        saveRecord(false);
    }

    private void skipMarkedOutro() {
        if(currentRecord==null || currentRecord.outroEndMs<=currentRecord.outroStartMs || player==null){Toast.makeText(this,"حدد بداية ونقطة تخطي النهاية أولاً",Toast.LENGTH_SHORT).show();return;}
        player.seekTo(currentRecord.outroEndMs);
    }

    private String detectEpisodeTag(String fileName) {
        if(fileName==null)return "";
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?i)(?:s(\\d{1,2})\\s*e(\\d{1,3})|(\\d{1,2})x(\\d{1,3}))").matcher(fileName);
        if(!m.find())return "";
        String season=m.group(1)!=null?m.group(1):m.group(3); String episode=m.group(2)!=null?m.group(2):m.group(4);
        return String.format(Locale.ROOT,"S%02dE%02d",Integer.parseInt(season),Integer.parseInt(episode));
    }

    private void skipMarkedIntro() {
        if (currentRecord == null || currentRecord.introEndMs <= currentRecord.introStartMs || player == null) {
            Toast.makeText(this,"حدد بداية ونهاية المقدمة يدوياً أولاً",Toast.LENGTH_SHORT).show(); return;
        }
        player.seekTo(currentRecord.introEndMs);
    }

    private void searchLibrary() {
        EditText input=new EditText(this); input.setHint("اسم الفيديو أو الحلقة");
        new AlertDialog.Builder(this).setTitle("بحث المكتبة المحلية").setView(input).setPositiveButton("بحث",(d,w)->{
            String q=input.getText().toString().trim().toLowerCase(Locale.ROOT); if(q.isEmpty())return;
            dbExecutor.execute(()->{ java.util.List<VideoRecord> all=database.records().all(); java.util.ArrayList<VideoRecord> found=new java.util.ArrayList<>();
                for(VideoRecord r:all) if((r.title+" "+r.uri).toLowerCase(Locale.ROOT).contains(q)) found.add(r);
                runOnUiThread(()->{ if(found.isEmpty()){Toast.makeText(this,"لا توجد نتائج محفوظة",Toast.LENGTH_SHORT).show();return;}
                    String[] labels=new String[found.size()]; for(int i=0;i<found.size();i++){VideoRecord r=found.get(i);labels[i]=r.title+" • "+(r.positionMs/60000)+" دقيقة";}
                    new AlertDialog.Builder(this).setTitle("نتائج المكتبة").setItems(labels,(x,n)->{try{videoUri=Uri.parse(found.get(n).uri);subtitleUri=found.get(n).subtitleUri.isEmpty()?null:Uri.parse(found.get(n).subtitleUri);playSelectedVideo();}catch(Exception ignored){}}).setNegativeButton("إغلاق",null).show();
                });
            });
        }).setNegativeButton("إلغاء",null).show();
    }

    private void shareLatestScreenshot() {
        if (capturedUris.isEmpty()) { Toast.makeText(this,"التقط صورة أولاً",Toast.LENGTH_SHORT).show(); return; }
        Uri uri=capturedUris.get(capturedUris.size()-1);
        Intent share=new Intent(Intent.ACTION_SEND); share.setType("image/jpeg"); share.putExtra(Intent.EXTRA_STREAM,uri); share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(share,"مشاركة لقطة CINEMATIC"));
    }

    @Override protected void onPause() {
        super.onPause();
        if (player != null && videoUri != null) { getPreferences(MODE_PRIVATE).edit().putLong("pos_" + videoUri.toString().hashCode(), player.getCurrentPosition()).apply(); saveRecord(true); }
        if (player != null) player.pause();
    }
    @Override public void finish() {
        Intent result = new Intent();
        result.putParcelableArrayListExtra("shotUris", capturedUris);
        result.putStringArrayListExtra("shotDates", capturedDates);
        result.putStringArrayListExtra("shotTimes", capturedTimes);
        result.putExtra("titleId", titleId);
        setResult(RESULT_OK, result);
        super.finish();
    }

    @Override protected void onDestroy() {
        if (equalizer != null) { try { equalizer.release(); } catch (Exception ignored) {} equalizer = null; }
        checkpointHandler.removeCallbacks(checkpointTask);
        dbExecutor.shutdown();
        sceneExecutor.shutdown();
        if (player != null) { playerView.setPlayer(null); player.release(); player = null; }
        super.onDestroy();
    }
}
