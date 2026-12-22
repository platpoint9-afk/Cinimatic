# CINEMATIC_Android - حزمة الميزات المتقدمة حسب الأولوية

تضم هذه الحزمة وحدات Java جاهزة للدمج + أيقونات PNG + خامات (`Textures`):

## الأولوية 1 — وظائف المشغل الأساسية (مُنفذة في `features/`):
- `AbRepeatManager.java` — تكرار مقطع محدد A-B.
- `FrameStepController.java` — التنقل إطاراً بإطار (Frame by Frame).
- `SleepTimerManager.java` — مؤقت النوم وإيقاف التشغيل تلقائياً.
- `SyncDelayManager.java` — تأخير/تقديم الصوت والترجمة (`Audio / Subtitle Delay`).
- `VideoPrefsManager.java` — حفظ إعدادات مستقلة لكل فيديو (السرعة، الموضع، تأخير الترجمة).
- `PinVaultManager.java` — حماية المجلد الخاص برمز PIN مشفّر (`SHA-256`).

## الأولوية 2 — إدارة المسلسلات:
- `EpisodeAutoPlayManager.java` — اكتشاف قرب نهاية الحلقة والانتقال التلقائي للحلقة التالية.

## الصور والخامات (`app/src/main/res/drawable-nodpi/`):
- أيقونات الميزات الجديدة (`img_ic_ab_repeat.png`, `img_ic_frame_step.png`, `img_ic_sleep_timer.png`, `img_ic_pin_lock.png`, `img_ic_sync.png`, `img_ic_next_ep.png`).
- خامات الواجهة (`tex_film_grain.png`, `tex_dot_matrix.png`, `tex_vignette_dark.png`, `tex_subtle_lines.png`).
