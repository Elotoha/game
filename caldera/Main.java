package fr.elotoha.caldera;

import android.app.Activity;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.media.*;
import android.os.Bundle;
import android.view.*;
import java.io.IOException;
import static java.lang.Math.*;
import static fr.elotoha.caldera.Arena.*;

public class Main extends Activity {
    Flight view;
    android.opengl.GLSurfaceView gpu;
    TunnelRenderer tunnelRenderer;
    final String[] titles={"ÉCLIPSE","ORBIT","REDLINE","SEISMIC","COURSE CONTRE LE DESTIN","GRAVITY WELL TOLL","IGNITE THE DRIVE"};
    final MediaPlayer[] tracks=new MediaPlayer[titles.length+2];
    static final int DESTIN=4, GRAVITY=5, IGNITE=6;
    int menuTrack=1;
    int selection, activeTrack=-1;
    boolean foreground, preview;
    int voiceStream;
    long nextVoice;
    final java.util.ArrayDeque<Integer> announcements=new java.util.ArrayDeque<>();
    SoundPool pool;
    int[] sounds = new int[PULSE_VOICE+1];
    boolean muted;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        muted = getPreferences(0).getBoolean("mute",false);
        AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build();
        pool = new SoundPool.Builder().setMaxStreams(14).setAudioAttributes(attrs).build();
        String[] clips = {"pulse","fracture","impact","alarm","voice0","voice1","voice2","voice3","voice4","voice5","voice6","voice7","voice8",
            "voice9","voice10","voice11","voice12","voice13","voice14",
            "shale","frost","metal","prism","collapse","pass","ray","urgency","jet","voice15"};
        try {
            for(int i=0;i<clips.length;i++) try(AssetFileDescriptor fd=getAssets().openFd(clips[i]+".ogg")) {
                sounds[i] = pool.load(fd,1);
            }
            tracks[0]=track(attrs,"eclipse.ogg");
            tracks[1]=track(attrs,"orbit.ogg");
            tracks[2]=track(attrs,"redline.ogg");
            tracks[3]=track(attrs,"seismic.ogg");
            tracks[DESTIN]=track(attrs,"course_contre_le_destin.mp3");
            tracks[GRAVITY]=track(attrs,"gravity_well_toll.mp3");
            tracks[IGNITE]=track(attrs,"ignite_the_drive.mp3");
            tracks[titles.length]=track(attrs,"crown.ogg");
            tracks[titles.length].setLooping(true);
            tracks[titles.length+1]=track(attrs,"pursuit.ogg");
            tracks[titles.length+1].setLooping(true);
            selection=getPreferences(0).getInt("track",DESTIN);
            view = new Flight();
            android.widget.FrameLayout layers=new android.widget.FrameLayout(this);
            gpu=new android.opengl.GLSurfaceView(this);
            gpu.setEGLContextClientVersion(3);
            gpu.setEGLConfigChooser(8,8,8,0,16,0);
            gpu.setPreserveEGLContextOnPause(true);
            tunnelRenderer=new TunnelRenderer(getAssets());
            gpu.setRenderer(tunnelRenderer);
            gpu.setRenderMode(android.opengl.GLSurfaceView.RENDERMODE_WHEN_DIRTY);
            layers.addView(gpu);
            layers.addView(view);
            setContentView(layers);
            view.requestFocus();
        } catch(IOException e) {
            throw new IllegalStateException(e);
        }
    }

    MediaPlayer track(AudioAttributes attrs,String name) throws IOException {
        try(AssetFileDescriptor fd=getAssets().openFd(name)) {
            MediaPlayer player=new MediaPlayer();
            player.setAudioAttributes(attrs);
            player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
            player.prepare();
            player.setOnCompletionListener(this::advanceTrack);
            return player;
        }
    }

    void announce() {
        long now=android.os.SystemClock.uptimeMillis();
        if(view.mode==1 && !announcements.isEmpty() && now>=nextVoice) {
            voiceStream=pool.play(sounds[announcements.remove()],voiceLevel,voiceLevel,3,0,1.02f);
            nextVoice=now+1590;
            duck=.94f;
        }
    }

    void advanceTrack(MediaPlayer finished) {
        if(activeTrack<0 || tracks[activeTrack]!=finished) return;
        int next=(activeTrack+1)%titles.length;
        activeTrack=-1;
        // Automatic transitions leave the user's saved starting track intact.
        if(view.mode==0 && !preview) menuTrack=next;
        else selection=next;
        if(fadeTrack!=next) tracks[next].seekTo(0);
        fadeTrack=-1;
        volume();
    }

    int fadeTrack=-1, rayStream, beatStream;
    float duck, closeDelay, mixerTick;
    int vibration=1;
    float musicLevel=1, effectsLevel=1, voiceLevel=1;

    int choice() {
        if(view.mode==1 && view.game.warp.active) return titles.length+1;
        if(view.mode==1 && view.game.launch) return titles.length;
        if(view.mode==1 && view.game.sector%5==0 && view.game.recap<=0) return titles.length;
        return view.mode==0 && !preview?menuTrack:selection;
    }

    void gain(int i,float envelope) {
        float level=(view.mode==1?.69f:.46f)*musicLevel*envelope;
        level*=i==DESTIN?.87f:i==GRAVITY?.82f:i>=titles.length?.67f:1;
        level*=1-.47f*min(1,duck*2);
        tracks[i].setVolume(level,level);
    }

    void volume() {
        boolean playing=foreground && view.mode!=2 && !muted;
        if(!playing || view.mode!=1) {
            pool.stop(rayStream);
            pool.stop(beatStream);
            rayStream=beatStream=0;
        }
        if(playing) pool.autoResume();
        else pool.autoPause();
        int next=playing?choice():-1;
        if(fadeTrack>=0 && fadeTrack!=next) tracks[fadeTrack].pause();
        fadeTrack=-1;
        if(activeTrack>=0 && activeTrack!=next) tracks[activeTrack].pause();
        activeTrack=next;
        if(next>=0) {
            gain(next,1);
            tracks[next].start();
        }
    }

    void mix(float dt) {
        if(!foreground || muted || view.mode==2) return;
        if(activeTrack!=choice()) {
            if(view.game.warp.active && view.game.warp.time<.08f) tracks[titles.length+1].seekTo(0);
            volume();
        }
        duck=max(0,duck-dt);
        closeDelay-=dt;
        mixerTick-=dt;
        if(mixerTick>0) return;
        mixerTick=.055f;
        Arena g=view.game;
        if(view.mode==1) {
            if(g.beamLength>0) {
                if(rayStream==0) rayStream=pool.play(sounds[RAY],.46f*effectsLevel,.46f*effectsLevel,2,-1,1);
                pool.setRate(rayStream,.8f+.92f*g.beamCharge);
            } else if(rayStream!=0) {pool.stop(rayStream); rayStream=0;}
            if(g.remaining<=10 && g.remaining>0 && !g.incoming) {
                if(beatStream==0) beatStream=pool.play(sounds[URGENCY],.34f*musicLevel,.34f*musicLevel,2,-1,1);
            } else if(beatStream!=0) {pool.stop(beatStream); beatStream=0;}
            if(closeDelay<=0) for(Body rock:g.rocks) {
                if(rock.kind<STAR && rock.r>65 && g.distance(rock,g.ship)<rock.r+85) {
                    g.sound(PASS,rock.x,1);
                    closeDelay=3;
                    break;
                }
            }
        }
        int i=activeTrack;
        if(i<0) return;
        float fade=i>=titles.length?0:max(0,1-(tracks[i].getDuration()-tracks[i].getCurrentPosition())/2200f);
        if(fade>0 && fadeTrack<0) {
            fadeTrack=(i+1)%titles.length;
            gain(fadeTrack,0);
            tracks[fadeTrack].seekTo(0);
            tracks[fadeTrack].start();
        }
        if(fadeTrack>=0) gain(fadeTrack,(float)sqrt(fade));
        gain(i,(float)sqrt(max(0,1-fade)));
    }

    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if(focus) getWindow().getDecorView().setSystemUiVisibility(5894);
        else if(view!=null) view.pause();
    }

    protected void onResume() {
        super.onResume();
        gpu.onResume();
        foreground=true;
        volume();
    }

    protected void onPause() {
        foreground=false;
        view.pause();
        volume();
        gpu.onPause();
        super.onPause();
    }

    protected void onDestroy() {
        for(MediaPlayer player:tracks) player.release();
        pool.release();
        super.onDestroy();
    }

    public void onBackPressed() {
        if(view.picker) view.picker=false;
        else if(view.settings) view.settings=false;
        else if(view.mode==1) view.pause();
        else if(view.mode!=0) view.change(0);
        else finish();
    }

    class Flight extends View {
        final int blue=0xff68ebff, gold=0xffffb85d, white=0xfff3f9ff;
        final int[] colors={0xffff763c,blue,gold,0xff85ffc1,0xffab9bff,0xffff827a,0xffa6ff79,0xffff597e,0xffffda63,0xffcb98ff};
        final int[] sparkColors={colors[0],blue,gold,0xffcdfaff,colors[3],colors[4],colors[5],colors[6],colors[7],0xffff5522};
        final String[] symbols={"III","»","◈","+","M","P","▲","L","★","◎"};
        final Paint brush = new Paint(7);
        final RectF rect = new RectF();
        final Bitmap sky, atlas;
        final Bitmap[] models=new Bitmap[3];
        final Rect frame=new Rect();
        final Bitmap fleet,armada,titanAtlas,novaSprite,janusHull;
        final Rect[] titanTiles={new Rect(0,0,624,520),new Rect(630,0,1254,520),
            new Rect(0,521,630,1254),new Rect(635,528,1254,1148)};
        final Rect[] newHulls={new Rect(32,0,600,570),new Rect(662,32,1222,558),
            new Rect(0,584,628,1218),new Rect(632,613,1249,1161)};
        final Rect[] hulls={new Rect(9,0,616,585),new Rect(632,0,1254,560),
            new Rect(0,587,601,1165),new Rect(604,562,1254,1205)};
        final ColorFilter[] tint={
            null,
            new ColorMatrixColorFilter(new float[]{
                .15f,.14f,.07f,0,0, .25f,.54f,.24f,0,8, .45f,.86f,.5f,0,34, 0,0,0,1,0}),
            new ColorMatrixColorFilter(new float[]{
                .55f,.81f,.32f,0,26, .34f,.58f,.21f,0,8, .08f,.18f,.04f,0,0, 0,0,0,1,0}),
            null // Diamond facets already contain their spectral colour.
        };
        final ColorFilter crystal=new ColorMatrixColorFilter(new float[]{
            .54f,.36f,.25f,0,0, .28f,.47f,.23f,0,0, .26f,.39f,.39f,0,0, 0,0,0,1,0});
        final ColorFilter diamondHit=new LightingColorFilter(0xffffff,0x324952);
        final ColorFilter hit=new LightingColorFilter(0xffffff,0x765034);
        final Rect shipTile=new Rect(627,627,1254,1254);
        final Typeface face = Typeface.create("sans-serif-black",Typeface.ITALIC);
        final Typeface small = Typeface.create("sans-serif-medium",0);
        int highest, chosen, page;
        boolean picker, course;
        boolean suspended;
        int mode, record=getPreferences(0).getInt("record",0);
        float scale, w, time, since;
        long previous;
        final float[] cx=new float[2], cy=new float[2], dx=new float[2], dy=new float[2];
        final int[] fingers={-1,-1};
        final Arena game = new Arena() {
            void award(int level,int rating) {
                String key="grade"+level;
                if(rating>getPreferences(0).getInt(key,0))
                    getPreferences(0).edit().putInt(key,rating).apply();
            }
            void feedback(int duration) {
                if(vibration==0 || !foreground) return;
                android.os.Vibrator v=(android.os.Vibrator)getSystemService(VIBRATOR_SERVICE);
                if(v==null || !v.hasVibrator()) return;
                if(android.os.Build.VERSION.SDK_INT>=26)
                    v.vibrate(android.os.VibrationEffect.createOneShot(duration,vibration==2?235:105));
                else v.vibrate(duration);
            }
            void sound(int id,float x,float pitch) {
                if(muted) return;
                if((id>=VOICE && id<STONE) || id==PULSE_VOICE) {
                    if(announcements.size()>2) announcements.removeFirst();
                    announcements.add(id);
                    return;
                }
                if(id==COLLAPSE || (id>=STONE && id<COLLAPSE && pitch<.92)) duck=.67f;
                float gain = effectsLevel*(id==FIRE?.15f:id==ALARM?.74f:id==JET?.24f:id>=STONE?.64f:.96f);
                float pan = max(0,min(1,x/width));
                pool.play(sounds[id],gain*(1-.75f*pan),gain*(.25f+.75f*pan),id==ALARM?2:1,0,pitch);
            }
        };

        Flight() throws IOException {
            super(Main.this);
            setFocusableInTouchMode(true);
            requestFocus();
            for(int i=0;i<config.length;i++) config[i]=getPreferences(0).getInt("option"+i,config[i]);
            configure();
            createMesh();
            try(java.io.InputStream stream=getAssets().open("nova.png")) {
                novaSprite=BitmapFactory.decodeStream(stream);
            }
            try(java.io.InputStream stream=getAssets().open("janus.webp")) {
                janusHull=BitmapFactory.decodeStream(stream);
            }
            try(java.io.InputStream stream=getAssets().open("titan.png")) {
                titanAtlas=BitmapFactory.decodeStream(stream);
            }
            try(java.io.InputStream stream=getAssets().open("armada.png")) {
                armada=BitmapFactory.decodeStream(stream);
            }
            android.content.SharedPreferences prefs=getPreferences(0);
            if(!prefs.contains("highest")) {
                boolean legacy=prefs.contains("record") || prefs.contains("track") || prefs.contains("mute");
                try {
                    android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
                    legacy|=info.lastUpdateTime>info.firstInstallTime;
                } catch(android.content.pm.PackageManager.NameNotFoundException ignored) {
                    // Retain the preference-based migration if package metadata is unavailable.
                }
                prefs.edit().putInt("highest",legacy?7:1).apply();
            }
            highest=chosen=prefs.getInt("highest",1);
            dome.addCircle(0,0,43,Path.Direction.CW);
            try(java.io.InputStream stream=getAssets().open("blast.webp")) {
                fire=BitmapFactory.decodeStream(stream);
            }
            for(int i=0;i<models.length;i++) {
                try(java.io.InputStream input=getAssets().open("rock"+i+".webp")) {
                    models[i]=BitmapFactory.decodeStream(input);
                }
            }
            try(java.io.InputStream stream=getAssets().open("fleet.png")) {
                fleet=BitmapFactory.decodeStream(stream);
            }
            sky=BitmapFactory.decodeStream(getAssets().open("sky.jpg"));
            atlas=BitmapFactory.decodeStream(getAssets().open("atlas.png"));

            brush.setTextAlign(Paint.Align.CENTER);
        }

        protected void onSizeChanged(int x,int y,int oldX,int oldY) {
            if(y==0) return;
            scale=y/H;
            w=x/scale;
            if(game.width>0) game.ship.x*=w/game.width;
            game.width=w;
        }

        void release(int i) {
            fingers[i]=-1;
            dx[i]=dy[i]=0;
            if(i==0) game.thrustX=game.thrustY=0;
            else {
                game.firing=false;
                game.stopBeam(false);
            }
        }

        void change(int next) {
            if(next!=1) {
                nextVoice=0;
                announcements.clear();
                if(voiceStream!=0) pool.stop(voiceStream);
            }
            if(next==0) {
                preview=false;
                suspended=mode==2;
                chosen=highest;
            }
            trigger=false;
            mode=next;
            since=0;
            release(0);
            release(1);
            volume();
        }

        void pause() {
            if(mode==1) change(2);
        }

        boolean settings, leftHand;
        float stickSize;
        final String[] controls={"MUSIQUE","EFFETS","VOIX","VIBRATIONS","ROTATION","JOYSTICKS","GAUCHER","AIDE À LA VISÉE"};
        final int[] config={4,4,4,1,1,1,0,0};
        final String[] levels={"NON","DOUCES","FORTES"};
        final String[] sizes={"PETITS","NORMAUX","GRANDS"};

        void configure() {
            musicLevel=config[0]*.25f;
            effectsLevel=config[1]*.25f;
            voiceLevel=config[2]*.25f;
            vibration=config[3];
            game.sensitivity=.75f+config[4]*.25f;
            stickSize=40+config[5]*15;
            leftHand=config[6]!=0;
            game.assist=config[7]!=0;
        }

        void options(Canvas c) {
            c.drawColor(0xe0050a18);
            label(c,"RÉGLAGES",w/2,58,32,white,true);
            for(int i=0;i<config.length;i++) {
                float y=104+i*52;
                brush.setColor(0xb51b3351);
                c.drawRoundRect(w/2-234,y-21,w/2+234,y+22,9,9,brush);
                label(c,controls[i],w/2-113,y+6,16,white,true);
                int n=config[i];
                String text=i<3?n*25+" %":i==3?levels[n]:i==4?(75+n*25)+" %":i==5?sizes[n]:n==1?"OUI":"NON";
                label(c,text,w/2+117,y+6,17,blue,true);
                label(c,"‹",w/2+24,y+9,26,gold,true);
                label(c,"›",w/2+208,y+9,26,gold,true);
            }
            label(c,"RETOUR",w/2,553,21,gold,true);
        }

        void adjust(float x,float y) {
            if(y>=510) {settings=false;return;}
            int i=round((y-104)/52);
            if(i<0 || i>=config.length || abs(x-w/2)>234) return;
            int choices=i<3?5:i<6?3:2;
            config[i]=(config[i]+(x<w/2+117?choices-1:1))%choices;
            getPreferences(0).edit().putInt("option"+i,config[i]).apply();
            configure();
            if(i==3) game.feedback(70);
            if(!muted && i==2) pool.play(sounds[VOICE],voiceLevel,voiceLevel,3,0,1);
            if(!muted && i==1) game.sound(FIRE,w/2,1);
        }

        public boolean onGenericMotionEvent(MotionEvent e) {
            if(mode!=1 || !e.isFromSource(InputDevice.SOURCE_JOYSTICK)) return super.onGenericMotionEvent(e);
            float x=e.getAxisValue(MotionEvent.AXIS_X), y=e.getAxisValue(MotionEvent.AXIS_Y);
            game.thrustX=abs(x)>.15f?x:0;
            game.thrustY=abs(y)>.15f?y:0;
            float a=e.getAxisValue(MotionEvent.AXIS_Z), b=e.getAxisValue(MotionEvent.AXIS_RZ);
            if(hypot(a,b)<.2) {
                a=e.getAxisValue(MotionEvent.AXIS_RX);
                b=e.getAxisValue(MotionEvent.AXIS_RY);
            }
            game.firing=trigger || hypot(a,b)>.25 || e.getAxisValue(MotionEvent.AXIS_RTRIGGER)>.35f;
            if(hypot(a,b)>.25) game.aim=(float)atan2(b,a);
            return true;
        }

        void restart() {
            if(mode==3 && game.duel) game.startChallenge(game.sector);
            else game.start(mode==0?chosen:game.sector);
        }

        boolean trigger;
        public boolean onKeyDown(int key,KeyEvent e) {
            if(!e.isFromSource(InputDevice.SOURCE_GAMEPAD)) return super.onKeyDown(key,e);
            if(e.getRepeatCount()!=0) return true;
            if(picker) {picker=false;return true;}
            if(settings) {settings=false;return true;}
            if(key==KeyEvent.KEYCODE_BUTTON_START || key==KeyEvent.KEYCODE_BUTTON_A && mode!=1) {
                if(mode==1) pause();
                else {
                    if(mode!=2 && !suspended) restart();
                    suspended=false;
                    change(1);
                }
                return true;
            }
            if(mode==1 && (key==KeyEvent.KEYCODE_BUTTON_A || key==KeyEvent.KEYCODE_BUTTON_R1)) {
                trigger=game.firing=true;
                return true;
            }
            return super.onKeyDown(key,e);
        }

        public boolean onKeyUp(int key,KeyEvent e) {
            if(key==KeyEvent.KEYCODE_BUTTON_A || key==KeyEvent.KEYCODE_BUTTON_R1) {
                trigger=game.firing=false;
                return true;
            }
            return super.onKeyUp(key,e);
        }

        public boolean onTouchEvent(MotionEvent e) {
            int action=e.getActionMasked(), index=e.getActionIndex();
            int id=e.getPointerId(index);
            float x=e.getX(index)/scale, y=e.getY(index)/scale;
            if(picker) {
                if(action==MotionEvent.ACTION_DOWN) pick(x-w/2,y);
                return true;
            }
            if(mode==2 && action==MotionEvent.ACTION_DOWN && abs(x-w/2)<162 && abs(y-541)<27) {
                change(0);
                suspended=false;
                return true;
            }
            if(settings) {
                if(action==MotionEvent.ACTION_DOWN) adjust(x,y);
                return true;
            }
            if(action==MotionEvent.ACTION_DOWN && (mode==0 || mode==2) && y<78 && (mode==0?x<166:x>w-166)) {
                settings=true;
                return true;
            }
            if(mode==0 && !suspended && action==MotionEvent.ACTION_DOWN && since>.3f && abs(x-w/2)<204 && y<67) {
                if(x>w/2) {
                    game.startDuel();
                    change(1);
                } else openPicker(true);
                return true;
            }
            if(mode==3 && since<1.25f) return true;
            if(action==MotionEvent.ACTION_DOWN && mode==0 && !suspended && abs(y-329)<25 && abs(x-w/2)<185) {
                if(abs(x-w/2)<105) openPicker(false);
                else chosen=1+(chosen-1+(x<w/2?highest-1:1))%highest;
                return true;
            }
            if(action==MotionEvent.ACTION_DOWN && mode==0 && abs(y-462)<27 && abs(x-w/2)<185) {
                selection=(selection+(x<w/2?titles.length-1:1))%titles.length;
                preview=true;
                getPreferences(0).edit().putInt("track",selection).apply();
                volume();
                return true;
            }
            if(action==MotionEvent.ACTION_CANCEL) {
                release(0);
                release(1);
            } else if(action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN) {
                if(y<78 && (mode==2?x<128:x>w-112)) {
                    if(mode==1) pause();
                    else if(action==MotionEvent.ACTION_DOWN && since>.35f) {
                        muted=!muted;
                        getPreferences(0).edit().putBoolean("mute",muted).apply();
                        volume();
                    }
                } else if(mode!=1) {
                    if(action==MotionEvent.ACTION_DOWN && since>.32f && abs(x-w/2)<162 && abs(y-395)<45) {
                        if(mode!=2 && !(mode==0 && suspended)) restart();
                        suspended=false;
                        change(1);
                    } else if(mode>1 && abs(x-w/2)<90 && abs(y-470)<28) change(0);
                } else {
                    int i=(x<w/2)!=leftHand?0:1;
                    if(fingers[i]==-1) {
                        fingers[i]=id;
                        cx[i]=x;
                        cy[i]=y;
                        if(i==1) game.firing=true;
                    }
                }
            } else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_POINTER_UP) {
                for(int i=0;i<2;i++) if(fingers[i]==id) release(i);
            } else if(action==MotionEvent.ACTION_MOVE && mode==1) {
                for(int i=0;i<2;i++) {
                    int k=e.findPointerIndex(fingers[i]);
                    if(k<0) continue;
                    float a=e.getX(k)/scale-cx[i], b=e.getY(k)/scale-cy[i];
                    float length=(float)hypot(a,b);
                    dx[i]=a/max(stickSize,length);
                    dy[i]=b/max(stickSize,length);
                    if(i==0) {
                        game.thrustX=dx[i];
                        game.thrustY=dy[i];
                    } else if(length>5) game.aim=(float)atan2(b,a);
                }
            }
            return true;
        }

        void label(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
            brush.setColor(color);
            brush.setTypeface(bold?face:small);
            brush.setTextSize(size);
            brush.setLetterSpacing(bold?.035f:.12f);
            brush.setShadowLayer(5,0,2,0xff000516);
            c.drawText(s,x,y,brush);
            brush.clearShadowLayer();
        }

        void ring(Canvas c,float x,float y,float radius,int color,float stroke) {
            brush.setColor(color);
            brush.setStrokeWidth(stroke);
            brush.setStyle(Paint.Style.STROKE);
            c.drawCircle(x,y,radius,brush);
            brush.setStyle(Paint.Style.FILL);
        }

        void fighter(Canvas c,float x,float y,float r,float radians) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(radians));
            rect.set(-r,-r,r,r);
            brush.setColor(white);
            c.drawBitmap(atlas,shipTile,rect,brush);
            c.restore();
        }

        void asteroid(Canvas c,int model,int kind,float x,float y,float r,float angle,boolean flash) {
            int index=((int)floor(angle*64/(2*PI)))&63;
            int left=(index%8)*224, top=(index/8)*224;
            frame.set(left,top,left+224,top+224);
            rect.set(x-r,y-r,x+r,y+r);
            brush.setColor(white);
            ColorFilter material=kind==0?crystal:tint[kind];
            brush.setColorFilter(flash?(kind==DIAMOND?diamondHit:hit):material);
            c.drawBitmap(models[model],frame,rect,brush);
            brush.setColorFilter(null);
        }

        void machine(Canvas c,Body b,float x,float y,int model,float radius) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(b.angle));
            rect.set(-radius,-radius,radius,radius);
            brush.setColor(white);
            if(b.flash>0) brush.setColorFilter(hit);
            if(model>=8) c.drawBitmap(titanAtlas,titanTiles[model-8],rect,brush);
            else if(model>=4) c.drawBitmap(armada,newHulls[model-4],rect,brush);
            else c.drawBitmap(fleet,hulls[model],rect,brush);
            brush.setColorFilter(null);
            c.restore();
        }

        void reactor(Canvas c,Body b,float x,float y) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(b.angle));
            for(int i=0;i<2;i++) {
                c.rotate(180);
                if(game.phase<=i+1) {
                    brush.setStyle(Paint.Style.STROKE);
                    float r=b.r*.54f;
                    rect.set(-r,-r,r,r);
                    brush.setColor(0xe3111931);
                    brush.setStrokeWidth(18);
                    c.drawArc(rect,-60,120,false,brush);
                    brush.setColor(0xff94a9c2);
                    brush.setStrokeWidth(8);
                    c.drawArc(rect,-60,120,false,brush);
                    brush.setColor(gold);
                    brush.setStrokeWidth(3);
                    for(int j=-55;j<60;j+=15) c.drawArc(rect,j,9,false,brush);
                    brush.setStyle(Paint.Style.FILL);
                } else {
                    flame(c,b.r*.48f,0,14,39+12*(float)sin(time*39));
                    arcs(c,50,0xafffa235,time*98,5,45);
                }
            }
            if(game.phase==3) {
                brush.setColor(0xe52c0a23);
                c.drawCircle(0,0,39,brush);
                arcs(c,35,0xffff643a,time*155,9,30);
                brush.setColor(0xffff7430);
                c.drawCircle(0,0,24+4*(float)sin(time*32),brush);
                brush.setColor(white);
                c.drawCircle(0,0,14,brush);
            }
            c.restore();
        }

        void janus(Canvas c,Body b,float x,float y,float r,boolean active) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(b.angle));
            rect.set(-r,-r,r,r);
            brush.setColor(white);
            if(b.flash>0 && active) brush.setColorFilter(hit);
            c.drawBitmap(janusHull,null,rect,brush);
            brush.setColorFilter(null);
            if(active) {
                // Reactor is slightly forward of the centre of the armour.
                c.save();
                c.translate(0,-r*.17f);
                arcs(c,32,game.phase==3?gold:0xafff6159,time*82,6,36);
                if(game.phase==3) {
                    brush.setColor(0x9fffdda1);
                    c.drawCircle(0,0,12+5*(float)sin(time*28),brush);
                    arcs(c,39,white,-time*128,4,36);
                }
                c.restore();
                if(game.launchDelay<=.85f) {
                    float charge=1-game.launchDelay/.85f;
                    if(game.broadsides) {
                        launchCue(c,r,90,charge);
                        launchCue(c,r,-90,charge);
                    } else launchCue(c,r,0,charge);
                }
            }
            c.restore();
        }

        void launchCue(Canvas c,float r,float angle,float charge) {
            c.save();
            c.rotate(angle);
            int tint=angle==0?0xffff5235:0xffffb346;
            brush.setColor(tint);
            brush.setAlpha(45+(int)(90*charge));
            c.drawCircle(0,r-10,15+17*charge,brush);
            brush.setColor(tint);
            brush.setStrokeWidth(3);
            for(int i=0;i<3;i++) {
                float y=r+13+i*14+charge*16;
                c.drawLine(-10,y,0,y+7,brush);
                c.drawLine(10,y,0,y+7,brush);
            }
            c.restore();
        }

        void warhead(Canvas c,Body b,float x,float y) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(b.angle)+90);
            c.scale(b.r/34,b.r/34);
            int beacon=b.guided && b.timer>0?gold:0xffff3b32;
            flame(c,0,26,10,37+8*(float)sin(time*59));
            brush.setColor(0xff3c1428);
            c.drawRoundRect(-14,-24,14,30,10,10,brush);
            brush.setColor(b.flash>0?white:0xffaf2633);
            c.drawRoundRect(-12,-27,12,24,9,9,brush);
            brush.setColor(0xffc7cfdf);
            c.drawRoundRect(-8,-18,8,13,5,5,brush);
            for(int side=-1;side<=1;side+=2) {
                brush.setColor(0xffe05532);
                brush.setStrokeWidth(7);
                c.drawLine(side*10,8,side*19,28,brush);
                brush.setColor(0xffffb442);
                brush.setStrokeWidth(2);
                c.drawLine(side*13,9,side*22,28,brush);
            }
            brush.setColor(0xff29162a);
            c.drawRoundRect(-6,-14,6,10,3,3,brush);
            brush.setColor(beacon);
            for(int i=0;i<3 && i*b.maxHp<3*b.hp;i++)
                c.drawRect(-4,4-7*i,4,8-7*i,brush);
            c.drawCircle(0,-25,10,brush);
            brush.setColor(white);
            c.drawCircle(0,-26,5,brush);
            if(b.guided) {
                if(b.timer>0) {
                    brush.setStyle(Paint.Style.STROKE);
                    brush.setColor(gold);
                    brush.setStrokeWidth(3);
                    c.drawArc(-41,-41,41,41,-90,360*b.timer,false,brush);
                    brush.setStyle(Paint.Style.FILL);
                } else arcs(c,40,beacon,time*200,4,34);
            }
            c.restore();
        }

        void fortress(Canvas c,Body b,float x,float y) {
            if(game.titan) {
                machine(c,b,x,y,10,b.r);
                c.save();
                c.translate(x,y);
                arcs(c,64,0xaaff57ce,time*51,6,42);
                arcs(c,72,white,-time*37,6,12);
                brush.setColor(0x66ff38d0);
                c.drawCircle(0,0,24+6*(float)sin(time*8),brush);
                if(game.bladeTime>=2 && game.bladeTime<2.8f) {
                    c.rotate((float)toDegrees(game.bladeAngle));
                    brush.setColor(0x50ff2780);
                    c.drawRect(121,-40,510,40,brush);
                    brush.setColor(0xffff6cb1);
                    brush.setStrokeWidth(3);
                    c.drawLine(130,0,510,0,brush);
                }
                c.restore();
                return;
            }
            boolean locked=game.ramTime>=2.1f && game.ramTime<3.25f;
            c.save();
            c.translate(x,y);
            if(locked) {
                c.save();
                c.rotate((float)toDegrees(game.ramAngle));
                brush.setColor(0x33ff4d21);
                c.drawRect(0,-92,410,92,brush);
                brush.setColor(0xeaff9d4c);
                brush.setStrokeWidth(3);
                c.drawLine(105,0,410,0,brush);
                c.restore();
            }
            machine(c,b,0,0,game.frost?6:3,b.r);
            arcs(c,78,locked?white:0xccff9429,-time*48,8,24);
            float pulse=1+.12f*(float)sin(time*(locked?22:5));
            brush.setColor(locked?0x99ff4f17:0x42ff9e22);
            c.drawCircle(0,0,29*pulse,brush);
            if(locked) ring(c,0,0,135*pulse,gold,3);
            c.restore();
        }

        void hunter(Canvas c,Body b,float x,float y) {
            c.save();
            c.translate(x,y);
            if(b.variant==2 && b.chargeTime>=1.55f && b.chargeTime<3.65f) {
                for(int i=0;i<4;i++) {
                    float radius=370-((time*198+i*90)%350);
                    arcs(c,radius,0x889978ff,time*145+i*18,5,39);
                }
            }
            int armor=b.variant==1?0xff39fcb0:b.variant==2?0xffad81ff:0xffff4c29;
            boolean locked=b.variant==0 && b.chargeTime>=1.6f && b.chargeTime<2.35f;
            if(locked) {
                c.rotate((float)toDegrees(b.chargeAngle));
                brush.setColor(0xaaff6246);
                brush.setStrokeWidth(3);
                c.drawLine(48,0,360,0,brush);
                c.rotate(-(float)toDegrees(b.chargeAngle));
            }
            int model=b.variant>=INTERCEPTOR?8+b.variant-INTERCEPTOR:b.variant>=3?b.variant+1:b.variant;
            if(b.variant==INTERCEPTOR) armor=blue;
            if(b.variant==SCARAB) armor=0xffafff57;
            machine(c,b,0,0,model,b.r*1.1f);
            arcs(c,b.r+2,locked?white:armor,-time*105,4,36);
            c.restore();
            brush.setColor(0xdd240d20);
            c.drawRect(x-40,y-61,x+40,y-55,brush);
            brush.setColor(gold);
            c.drawRect(x-40,y-61,x-40+80f*b.hp/b.maxHp,y-55,brush);
        }

        void drawBody(Canvas c,Body b,boolean ship) {
            if(b==game.cargo) {
                freighter(c,b);
                return;
            }
            float r=ship?35:b.r;
            float x=(b.x+w)%w, y=(b.y+H)%H;
            float ox=x<r?w:x>w-r?-w:0, oy=y<r?H:y>H-r?-H:0;
            if(b.entering) {
                x=b.x;
                y=b.y;
                ox=oy=0;
            }
            for(int i=0;i<=(ox==0?0:1);i++) for(int j=0;j<=(oy==0?0:1);j++) {
                float px=x+i*ox, py=y+j*oy;
                if(ship) modules(c,px,py,b.angle);
                else if(b.kind==WARHEAD) warhead(c,b,px,py);
                else if(b.kind==BOT) machine(c,b,px,py,5,22);
                else if(b.kind==HUNTER && b.texture==7) {
                    machine(c,b,px,py,b.variant==3?6:3,b.r);
                    ring(c,px,py,36,b.variant==3?blue:gold,2);
                }
                else if(b.kind==HUNTER) hunter(c,b,px,py);
                else if(b==game.boss && game.janus) janus(c,b,px,py,r,true);
                else if(b==game.boss) {
                    fortress(c,b,px,py);
                    reactor(c,b,px,py);
                }
            }
            if(!ship && b.protection>0) {
                ring(c,x,y,r*.9f,0x99ffffff,1.6f);
            }
        }

        final Path mesh=new Path();
        final Path jet=new Path();
        final Bitmap fire;
        final Path dome=new Path();
        final Shader bubble=new RadialGradient(0,0,48,
            new int[]{0x00000000,0x151adfff,0x5957daff,0xe6bcffff,0x003298ff},
            new float[]{0,.54f,.85f,.93f,1},Shader.TileMode.CLAMP);
        final Shader plasmaJet=new LinearGradient(0,0,0,1,
            new int[]{0xffffffff,0xff75ffff,0xba258aff,0x006e47ff},
            new float[]{0,.22f,.52f,1},Shader.TileMode.CLAMP);

        void createMesh() {
            for(int i=-4;i<=4;i++) for(int j=-4;j<=4;j++) {
                float x=i*12, y=13.856f*(j+(i&1)*.5f);
                for(int k=0;k<6;k++) {
                    float px=x+8*(float)cos(k*PI/3), py=y+8*(float)sin(k*PI/3);
                    if(k==0) mesh.moveTo(px,py);
                    else mesh.lineTo(px,py);
                }
                mesh.close();
            }
            jet.moveTo(-1,0);
            jet.cubicTo(-1.3f,.23f,-.2f,.74f,0,1);
            jet.cubicTo(.2f,.74f,1.3f,.23f,1,0);
            jet.close();
        }

        void arcs(Canvas c,float radius,int color,float angle,int count,float sweep) {
            rect.set(-radius,-radius,radius,radius);
            brush.setColor(color);
            brush.setStyle(Paint.Style.STROKE);
            brush.setStrokeWidth(2);
            for(int i=0;i<count;i++) c.drawArc(rect,angle+i*360f/count,sweep,false,brush);
            brush.setStyle(Paint.Style.FILL);
        }

        void shield(Canvas c,Body ship) {
            c.save();
            c.translate(ship.x,ship.y);
            float pulse=1+.026f*(float)sin(time*7);
            c.scale(pulse,pulse);
            brush.setColor(white);
            brush.setShader(bubble);
            c.drawCircle(0,0,48,brush);
            brush.setShader(null);
            c.rotate(time*19);
            c.save();
            c.clipPath(dome);
            brush.setStyle(Paint.Style.STROKE);
            brush.setStrokeWidth(.8f);
            brush.setColor(0x55abeaff);
            c.drawPath(mesh,brush);
            brush.setStyle(Paint.Style.FILL);
            c.restore();
            int edge=game.power[2]>0?gold:blue;
            arcs(c,48,edge,time*56,6,42);
            arcs(c,42,white,-time*105,3,14);
            for(int i=0;i<6;i++) {
                c.rotate(60);
                brush.setColor(edge);
                c.drawCircle(45,0,2.4f,brush);
            }
            c.restore();
        }

        void capsule(Canvas c,Body p) {
            c.save();
            c.translate(p.x,p.y+4*(float)sin(3*time+p.x));
            int color=colors[p.kind];
            brush.setColor(color);
            brush.setAlpha(42);
            c.drawCircle(0,0,28,brush);
            brush.setColor(0xf309132b);
            c.drawCircle(0,0,21,brush);
            ring(c,0,0,20,color,1.5f);
            arcs(c,25,color,85*time,3,78);
            arcs(c,23,white,-110*time,3,11);
            if(p.kind==PULSE) {
                for(int i=0;i<3;i++) {
                    float age=(time+i/3f)%1;
                    ring(c,0,0,2+14*age,Color.argb((int)(255*(1-age)),205,148,255),2);
                }
                brush.setColor(white);
                c.drawCircle(0,0,3,brush);
            } else label(c,symbols[p.kind],0,7,20,color,true);
            c.rotate(time*92);
            for(int i=0;i<3;i++) {
                c.rotate(120);
                brush.setColor(color);
                c.drawCircle(25,0,3.8f,brush);
                brush.setColor(white);
                c.drawCircle(25,0,1.8f,brush);
            }
            c.restore();
        }

        void flame(Canvas c,float x,float y,float width,float length) {
            c.save();
            c.translate(x,y);
            c.scale(width,length);
            brush.setColor(white);
            brush.setShader(plasmaJet);
            c.drawPath(jet,brush);
            c.scale(.48f,.64f);
            c.drawPath(jet,brush);
            brush.setShader(null);
            c.restore();
        }

        void propulsion(Canvas c,Body ship) {
            c.save();
            c.translate(ship.x,ship.y);
            c.rotate((float)toDegrees(ship.angle)+90);
            float thrust=(float)hypot(game.thrustX,game.thrustY);
            for(int i=-1;i<=1;i+=2) {
                float length=9+thrust*(36+game.engine*5+7*(float)sin(time*47+i));
                flame(c,i*10,26,5+thrust*2,length);
                if(thrust>.1f) {
                    for(int j=0;j<7;j++) {
                        float f=(time*2.7f+j*.143f)%1;
                        brush.setColor(blue);
                        brush.setAlpha((int)(210*(1-f)));
                        c.drawCircle(i*10+5*(float)sin(j*27+i),32+f*length*1.35f,1.6f-f,brush);
                    }
                }
            }
            c.restore();
        }

        void freighter(Canvas c,Body b) {
            c.save();
            c.translate(b.x,b.y);
            c.rotate(b.vx>0?90:-90);
            for(int side=-1;side<=1;side+=2) {
                flame(c,side*19,19,6,23+5*(float)sin(time*38));
                brush.setColor(0xff46627b);
                c.drawRoundRect(side*19-9,-17,side*19+9,21,6,6,brush);
                brush.setColor(gold);
                c.drawRoundRect(side*19-7,-11,side*19+7,16,3,3,brush);
                brush.setColor(0xff713828);
                for(int j=-6;j<=10;j+=8) c.drawRect(side*19-7,j,side*19+7,j+2,brush);
            }
            fighter(c,0,0,25,0);
            if(b.flash>0) ring(c,0,0,32,white,3);
            c.restore();
        }

        final Shader shine=new RadialGradient(0,0,1,new int[]{0xffffefcf,0xaaff7829,0x00ff4916},
            new float[]{0,.26f,1},Shader.TileMode.CLAMP);
        final Shader frostLight=new RadialGradient(0,0,1,0xffdcffff,0x006890ff,Shader.TileMode.CLAMP);

        void radiance(Canvas c,Body b,float radius,float opacity) {
            c.save();
            c.translate(b.x,b.y);
            c.scale(radius,radius);
            brush.setColor(white);
            brush.setAlpha((int)(255*opacity));
            brush.setShader(b.kind==DIAMOND?frostLight:shine);
            c.drawCircle(0,0,1,brush);
            brush.setShader(null);
            c.restore();
        }

        void explosion(Canvas c,Body b) {
            float t=1-b.life;
            if(b.r>105) {
                radiance(c,b,2.7f*b.r,max(0,1-4*t)*.81f);
            }
            int k=min(35,(int)(t*36));
            int left=k%6*192, top=k/6*192;
            frame.set(left,top,left+192,top+192);
            c.save();
            c.translate(b.x,b.y);
            float wave=b.r*(float)sqrt(t)*1.24f;
            ring(c,0,0,wave,Color.argb((int)(195*b.life*b.life),255,194,98),1+4*b.life);
            if(t<.28f) {
                brush.setColor(Color.argb((int)(225*(1-t/.28f)),255,240,184));
                c.drawOval(-b.r*1.5f,-4,b.r*1.5f,4,brush);
            }
            c.rotate((float)toDegrees(b.angle)+t*18);
            rect.set(-b.r,-b.r,b.r,b.r);
            brush.setColor(white);
            if(b.kind==DIAMOND) brush.setColorFilter(tint[1]);
            brush.setAlpha(145);
            c.drawBitmap(fire,frame,rect,brush);
            brush.setAlpha(255);
            brush.setColorFilter(null);
            c.restore();
        }

        void modules(Canvas c,float x,float y,float angle) {
            if(game.weapons<2 && game.power[PULSE]<=0) return;
            c.save();
            c.translate(x,y);
            if(game.burstLeft>0) {
                c.save();
                c.rotate((float)toDegrees(game.flameAngle));
                float slide=min(1,game.burstLeft*13);
                brush.setColor(0xff152438);
                c.drawRoundRect(2,-5,9+16*slide,5,3,3,brush);
                brush.setColor(0xffa4bdd2);
                c.drawRoundRect(4,-3,8+14*slide,3,2,2,brush);
                brush.setColor(gold);
                c.drawRect(5+16*slide,-4,9+16*slide,4,brush);
                c.restore();
            }
            if(game.power[PULSE]>0) {
                c.rotate((float)toDegrees(angle)+90);
                for(int side=-1;side<=1;side+=2) {
                    float px=side*26;
                    brush.setColor(0xff182336);
                    c.drawCircle(px,16,6,brush);
                    ring(c,px,16,5,0xffac9dff,1.5f);
                    brush.setColor(white);
                    c.drawCircle(px,16,1+2*(1-game.pulseDelay/PULSE_PERIOD),brush);
                }
            }
            c.restore();
        }

        void shock(Canvas c,Body wave) {
            int alpha=(int)(220*(1-wave.r/300));
            for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) {
                float x=wave.x+i*w, y=wave.y+j*H;
                if(x < -wave.r || x>w+wave.r || y < -wave.r || y>H+wave.r) continue;
                ring(c,x,y,wave.r,Color.argb(alpha,177,154,255),4);
                ring(c,x,y,wave.r*.92f,Color.argb(alpha/2,112,215,255),10);
            }
        }

        final Shader waveGlass=new RadialGradient(0,0,1,
            new int[]{0x998deaff,0x16637eff,0x515894ff,0xd4a9fcff,0x0053ddff},
            new float[]{0,.32f,.78f,.94f,1},Shader.TileMode.CLAMP);

        void seismic(Canvas c,Tremor orb) {
            float strength=orb.life/3.1f;
            float radius=orb.r*(1+.04f*(float)sin(time*67));
            for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) {
                float x=orb.x+i*w, y=orb.y+j*H;
                if(x < -radius || x>w+radius || y < -radius || y>H+radius) continue;
                c.save();
                c.translate(x,y);
                c.save();
                c.scale(radius,radius);
                brush.setColor(white);
                brush.setAlpha((int)(255*strength));
                brush.setShader(waveGlass);
                c.drawCircle(0,0,1,brush);
                brush.setShader(null);
                c.restore();
                int color=Color.argb((int)(240*strength),120,235,255);
                arcs(c,radius,color,time*152,8,32);
                c.rotate(time*97);
                for(int n=0;n<3;n++) {
                    c.rotate(60);
                    c.save();
                    c.scale(1,.4f+.14f*(float)sin(time*31));
                    ring(c,0,0,radius*.92f,color,1.8f);
                    c.restore();
                }
                c.restore();
            }
        }

        final Shader fadeBeam=new LinearGradient(0,0,1,0,
            new int[]{0xffffffff,0xffff5360,0x00ff104d},new float[]{0,.19f,1},Shader.TileMode.CLAMP);

        void beam(Canvas c,Body ship) {
            if(game.beamLength<=0) return;
            c.save();
            c.translate(ship.x,ship.y);
            c.rotate((float)toDegrees(ship.angle));
            c.translate(29,0);
            float length=game.beamLength-29;
            float power=game.beamCharge;
            float core=(1.1f+6*power)*(.97f+.06f*(float)sin(time*80));
            if(game.beamTarget==null || game.missTime>0) {
                c.scale(length,1);
                brush.setShader(fadeBeam);
                for(int i=4;i>0;i--) {
                    brush.setAlpha(i==1?255:40);
                    c.drawRect(0,-i,1,i,brush);
                }
                brush.setShader(null);
            } else {
                for(int i=5;i>0;i--) {
                    brush.setColor(i==1?white:Color.argb(230/i,255,36,82));
                    c.drawRect(0,-i*core,length,i*core,brush);
                }
                brush.setColor(0xaaffbd70);
                for(int i=0;i<6;i++) {
                    float x=length*((time*2+i/6f)%1);
                    c.drawOval(x-8,-core*1.6f,x+8,core*1.6f,brush);
                }
                c.translate(length,0);
                brush.setColor(0x7aff4234);
                c.drawCircle(0,0,8+core*3,brush);
                brush.setColor(white);
                c.drawCircle(0,0,core*1.7f,brush);
                brush.setStrokeWidth(1.7f);
                c.rotate(time*210);
                for(int i=0;i<9;i++) {
                    c.rotate(40);
                    c.drawLine(4,0,12+core*(2+(float)sin(i+time*29)),0,brush);
                }
            }
            c.restore();
        }

        void missile(Canvas c,Body b) {
            c.save();
            c.translate(b.x,b.y);
            c.rotate((float)toDegrees(b.angle)+90);
            flame(c,0,10,5,26+7*(float)sin(time*51));
            brush.setColor(0xffdf4931);
            c.drawRoundRect(-7,4,7,10,2,2,brush);
            brush.setColor(0xffcedde8);
            c.drawRoundRect(-4,-12,4,11,4,4,brush);
            brush.setColor(0xff486589);
            c.drawRect(-4,1,4,4,brush);
            brush.setColor(0xffff622b);
            c.drawOval(-4,-14,4,-5,brush);
            brush.setColor(white);
            c.drawRect(-2,-9,0,7,brush);
            c.restore();
        }

        void playfield(Canvas c) {
            Body ship=game.ship;
            for(Body b:game.rocks) {
                if(b.kind>STAR && !b.krakenHull) drawBody(c,b,false);
                if(b.singularity) continue;
                if(b.kind<STAR && b.protection>0) ring(c,b.x,b.y,b.r*.9f,0x99ffffff,1.6f);
                if(b.burn>0) flame(c,b.x,b.y,10,32);
                if(b.stun>0) ring(c,b.x,b.y,b.r,blue,2);
            }
            if(game.detached>0) machine(c,game.panel,game.panel.x,game.panel.y,11,45*game.detached);
            if(game.wreck!=null && !game.wreck.krakenHull) {
                Body dead=game.wreck;
                float r=dead.r*min(1,game.collapse*2);
                if(dead.janusHull) janus(c,dead,dead.x,dead.y,r,false);
                else machine(c,dead,dead.x,dead.y,game.titan?10:game.frost?6:3,r);
            }
            for(Body a:game.arcs) {
                for(int j=3;j>0;j--) {
                    brush.setColor(j==1?white:0x5684caff);
                    brush.setStrokeWidth(j*j);
                    c.drawLine(a.x,a.y,a.vx,a.vy,brush);
                }
            }
            if(game.titan && game.boss!=null && !game.boss.entering) {
                Body plate=game.blade;
                for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) {
                    float x=plate.x+i*w, y=plate.y+j*H;
                    if(x < -82 || y < -82 || x>w+82 || y>H+82) continue;
                    machine(c,plate,x,y,11,82);
                }
            }
            for(Tremor orb:game.tremors) seismic(c,orb);
            beam(c,ship);
            if(game.pulse.r>0) shock(c,game.pulse);
            for(Body blast:game.blasts) explosion(c,blast);
            for(Body p:game.sparks) {
                brush.setColor(sparkColors[p.kind]);
                brush.setAlpha(min(255,(int)(p.life*520)));
                brush.setStrokeWidth(p.r);
                c.drawLine(p.x,p.y,p.x-p.vx*.028f,p.y-p.vy*.028f,brush);
            }
            for(Body b:game.shots) {
                if(b.kind==PRISM) {
                    for(int i=-1;i<=1;i++) {
                        brush.setColor(i==0?white:i<0?0xff77eaff:0xffff83e2);
                        brush.setStrokeWidth(2);
                        c.drawLine(b.x,b.y,b.x-b.vx*.085f+i*b.vy*.01f,b.y-b.vy*.085f-i*b.vx*.01f,brush);
                    }
                    continue;
                }
                if(b.kind==FLAME) {
                    float age=1-b.life/.34f;
                    c.save();
                    c.translate(b.x,b.y);
                    c.rotate((float)toDegrees(b.angle));
                    brush.setColor(Color.argb((int)(165*(1-age)),255,76,15));
                    c.drawOval(-24,-8-9*age,18,8+9*age,brush);
                    brush.setColor(Color.argb((int)(255*(1-age)),255,227,99));
                    c.drawOval(-17,-5,13,5,brush);
                    c.restore();
                    continue;
                }
                if(b.kind==MISSILE) missile(c,b);
            }
            for(Body p:game.items) {
                if(p.life<2 && sin(time*30)<0) continue;
                capsule(c,p);
            }
            if(game.hull>0) {
                if(game.portal>0) {
                    float r=game.portal*60;
                    ring(c,game.nova.x,game.nova.y,r,blue,3);
                    ring(c,game.nova.x,game.nova.y,r*.73f,white,1);
                }
                if(game.power[NOVA]>0) for(int j=0;j<(game.tier(NOVA)==3?2:1);j++) {
                    Body n=j==0?game.nova:game.twin;
                    c.save();
                    c.translate(n.x,n.y);
                    c.rotate(90+(float)toDegrees(n.angle));
                    brush.setColor(0x31ffcf48);
                    c.drawCircle(0,0,22+2*(float)sin(time*7),brush);
                    for(int x=-6;x<=6;x+=12) {
                        brush.setColor(0x9953faff);
                        c.drawOval(x-3,11,x+3,24+4*(float)sin(time*39),brush);
                    }
                    rect.set(-20,-20,20,20);
                    brush.setColor(white);
                    c.drawBitmap(novaSprite,null,rect,brush);
                    if(n.flash>0) ring(c,0,1,5,0xffff6948,2);
                    if(game.tier(NOVA)>1) for(int x=-8;x<=8;x+=16) {
                        brush.setColor(gold);
                        c.drawRoundRect(x-2,-20,x+2,-10,2,2,brush);
                    }
                    c.restore();
                }
                float speed=(float)hypot(ship.vx,ship.vy);
                if(speed>25) {
                    c.save();
                    c.translate(ship.x,ship.y);
                    c.rotate((float)toDegrees(atan2(ship.vy,ship.vx)));
                    brush.setColor(0x9ca6ebff);
                    brush.setStrokeWidth(2);
                    float offset=51+min(18,speed*.06f);
                    c.drawLine(offset-6,-6,offset,0,brush);
                    c.drawLine(offset-6,6,offset,0,brush);
                    c.restore();
                }
                propulsion(c,ship);
                drawBody(c,ship,true);
                if(game.power[2]>0 || game.grace>0) shield(c,ship);
            }
        }

        void hud(Canvas c) {
            brush.setColor(0xb90a162c);
            c.drawRoundRect(34,21,202,41,7,7,brush);
            brush.setColor(game.hull<=1?colors[0]:blue);
            c.drawRoundRect(37,24,37+32.4f*game.hull,38,5,5,brush);
            label(c,"COQUE  "+game.hull+"/5    M "+game.engine,118,62,13,white,false);
            label(c,themes[game.theme]+"  "+game.sector,118,84,14,gold,false);
            if(game.recap>0) {
                c.save();
                c.translate(w/2,Math.max(0,game.recap-2.37f)*-280);
                brush.setColor(0xe009152c);
                c.drawRoundRect(-226,72,226,228,18,18,brush);
                label(c,"SECTEUR "+game.completed+"   /   RANG "+ranks[game.grade],0,111,26,gold,true);
                label(c,"DESTRUCTION   "+game.destroyedPoints+"     ×"+game.peak+" MAX",0,148,16,white,false);
                label(c,"TEMPS  +"+game.timeBonus+"      COQUE  +"+game.cleanBonus,0,177,16,blue,false);
                label(c,"SCORE   "+game.score,0,209,18,white,true);
                if(game.launch && !game.duel) label(c,"PORTAIL   /   HYPERESPACE",0,258,19,blue,true);
                c.restore();
            } else {
            if(game.remaining==0)
                label(c,"PROLONGATION",w/2,40,20,colors[0],true);
            else label(c,""+(int)ceil(game.remaining)+" s",w/2,43,33,game.remaining<=10?colors[0]:white,true);
            label(c,""+game.score+(game.comboTime>0?"   ×"+game.combo:""),w/2,68,16,gold,true);
            if(game.encounter!=SURVIVE && game.remaining>0 && game.remaining<=1.5f)
                label(c,"ALERTE   /   "+hunters[game.variant],w/2,163,26,colors[0],true);
            if(game.cargoDelay>0 && game.cargoDelay<=1.3f)
                label(c,"TRANSPORT   /   BONUS",w/2,163,23,gold,true);
            if(game.banner>0) {
                if(game.exitTitle>0)
                    label(c,game.warp.energy>0?"ÉCHAPPÉE   +"+game.warp.points:"PORTAIL DE SECOURS",w/2,265,20,gold,true);
                if(game.incoming && system>=0) label(c,regions[system],w/2,120,14,blue,false);
                String title=game.sectorTitle();
                label(c,game.incoming?"SECTEUR  "+game.sector+"   /   "+title:game.squad==STAR?"ALERTE   /   ÉTOILES":"ALERTE   /   TRAQUEUR",
                    w/2,163,28,game.incoming?white:colors[0],true);
                if(game.incoming && game.sector>=2 && game.sector<=3)
                    label(c,"+  "+Arena.modules[game.weapons],w/2,198,18,gold,false);
                if(game.incoming && game.kraken)
                    label(c,"BRISE LE BOUCLIER BLEU ET VISE LE CŒUR",w/2,203,17,blue,false);
                if(game.incoming && game.abyss())
                    label(c,"GRAVITÉ FORTE   /   GARDE TES DISTANCES",w/2,232,16,blue,false);
                if(game.incoming && game.sector==6)
                    label(c,"+  MISSILES RAPIDES",w/2,198,18,gold,false);
                if(game.incoming && (game.encounter==DIAMOND_FIELD || game.encounter==GOLIATH))
                    label(c,"NOVA   +   MISSILES II   +   PLASMA",w/2,226,18,blue,false);
                if(game.incoming && game.sector==8)
                    label(c,"+  FLAMMES CONTINUES",w/2,198,18,gold,false);
            }
            }
            if(game.boss!=null) {
                boolean exposed=game.kraken?game.hydra.guard==null || game.hydra.opening>0:game.phase==3;
                label(c,game.bossName()+(exposed?"   /   CŒUR EXPOSÉ":"   /   "+game.phase),w/2,94,14,gold,false);
                if(game.kraken) for(Kraken.Arm a:game.hydra.arms) {
                    float x=w/2-114+a.index*39;
                    brush.setColor(0x99576175);
                    c.drawRect(x,112,x+33,116,brush);
                    brush.setColor(a==game.hydra.guard?blue:gold);
                    c.drawRect(x,112,x+33*a.hp/(float)a.maxHp,116,brush);
                }
                brush.setColor(0xcc341017);
                c.drawRect(w/2-115,100,w/2+115,108,brush);
                brush.setColor(colors[0]);
                c.drawRect(w/2-115,100,w/2-115+230f*game.boss.hp/game.bossHealth,108,brush);
            }
            if(game.beamTarget!=null && game.missTime>0) {
                Body target=game.beamTarget;
                float radius=target.r*.85f+9;
                ring(c,target.x,target.y,radius,0x88ffb35a,1);
                brush.setColor(gold);
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(3);
                c.drawArc(target.x-radius,target.y-radius,target.x+radius,target.y+radius,
                    -90,360-180*game.missTime,false,brush);
                brush.setStyle(Paint.Style.FILL);
            }
            if(game.power[LASER]>0 && game.beamLocked)
                label(c,"RECHARGE LASER",w/2,H-42,16,white,true);
            int row=0;
            for(int i=0;i<names.length;i++) if(game.power[i]>0 && i!=MOTOR)
                label(c,names[i]+(game.tier(i)==3?" III":game.tier(i)==2?" II":"")+(i==3?"":"  "+(int)ceil(game.power[i])),w-184,40+24*row++,15,colors[i],false);
            brush.setColor(white);
            for(int i=0;i<2;i++) c.drawRect(w-64+11*i,24,w-58+11*i,46,brush);
            for(int i=0;i<2;i++) {
                boolean active=fingers[i]>=0;
                float x=active?cx[i]:(i==0)!=leftHand?125:w-125, y=active?cy[i]:481;
                ring(c,x,y,stickSize+3,0x75b9e8ff,1.8f);
                brush.setColor(active?0x995deaff:0x40b9e8ff);
                c.drawCircle(x+dx[i]*stickSize*.92f,y+dy[i]*stickSize*.92f,22,brush);
                if(!active) label(c,i==0?"POUSSÉE":"TIR",x,568,13,white,false);
            }
        }

        void openPicker(boolean inTunnel) {
            picker=true;
            course=inTunnel;
            page=0;
        }

        void pick(float x,float y) {
            if(abs(x)>303 || y<60 || y>540) {picker=false;return;}
            if(abs(y-493)<28) {
                if(abs(x)<96) picker=false;
                else page=max(0,min((checkpointCount(highest)-1)/12,page+(x<0?-1:1)));
                return;
            }
            if(abs(y-409)<31) {
                picker=false;
                if(x<0) game.startChallenge(6);
                else game.start(highest);
                change(1);
                return;
            }
            for(int i=0;i<12 && page*12+i<checkpointCount(highest);i++) {
                if(abs(x-((i%4)*140-210))>65 || abs(y-(182+69*(i/4)))>29) continue;
                int level=checkpoint(highest,page*12+i);
                picker=false;
                if(course) {
                    tracks[titles.length+1].seekTo(0);
                    game.train(level);
                } else game.start(level);
                change(1);
                return;
            }
        }

        void pickerPanel(Canvas c) {
            c.drawColor(0xa1030711);
            c.save();
            c.translate(w/2,0);
            brush.setColor(0xf7091931);
            c.drawRoundRect(-303,60,303,540,24,24,brush);
            label(c,course?"COURSE 3D":"SECTEURS",0,106,26,white,true);
            label(c,course?"Entraînement • Choisis ton parcours":"Choisis le secteur de départ",0,135,16,blue,false);
            int count=checkpointCount(highest);
            for(int i=0;i<12 && page*12+i<count;i++) {
                int level=checkpoint(highest,page*12+i);
                float x=(i%4)*140-210,y=182+69*(i/4);
                brush.setColor(level==highest?0xff58422c:0xff173957);
                c.drawRoundRect(x-64,y-28,x+64,y+28,10,10,brush);
                label(c,""+level,x,y+8,22,level==highest?gold:white,true);
            }
            brush.setColor(0xff392a57);
            c.drawRoundRect(-274,378,-6,440,12,12,brush);
            brush.setColor(0xff47341d);
            c.drawRoundRect(6,378,274,440,12,12,brush);
            label(c,"DÉFI TROU NOIR",-140,416,17,0xffdac2ff,true);
            label(c,"CAMPAGNE   •   "+highest,140,416,17,gold,true);
            if(page>0) label(c,"‹   PRÉCÉDENT",-193,499,15,blue,true);
            if((page+1)*12<count) label(c,"SUIVANT   ›",193,499,15,blue,true);
            label(c,"RETOUR",0,499,16,white,true);
            c.restore();
        }

        void menu(Canvas c) {
            if(picker) {pickerPanel(c);return;}
            if(settings) {options(c);return;}
            if(mode==0 || mode==2) {
                if(mode==2) c.drawColor(0xe0050a18);
                asteroid(c,0,0,.063f*w,170,174,time*.064f,false);
                asteroid(c,1,1,.91f*w,477,141,-time*.095f,false);
                asteroid(c,2,2,.8f*w,97,46,time*.15f,false);
                fighter(c,w/2,112+5*(float)sin(time*2),49,.32f);
            } else c.drawColor(0xb2040919);
            if(mode==0 || mode==2) label(c,"RÉGLAGES",mode==0?86:w-86,43,16,gold,true);
            label(c,muted?"SON  ×":"SON  +",mode==2?64:w-64,43,15,white,false);
            label(c,mode==3?"IMPACT":"C A L D E R A",w/2,232,min(78,w*.076f),white,true);
            String summary="SECTEUR   "+game.sector+"     /     SCORE   "+game.score;
            if(mode==0 && !suspended) {
                brush.setColor(0xe510263f);
                c.drawRoundRect(w/2-202,12,w/2-5,60,12,12,brush);
                c.drawRoundRect(w/2+5,12,w/2+202,60,12,12,brush);
                label(c,"COURSE 3D",w/2-104,43,17,blue,true);
                label(c,"DÉFI KRAKEN",w/2+104,43,17,gold,true);
                if(game.practice && since<5)
                    label(c,"ANNEAUX   "+game.warp.rings+" / 18     •     "+(game.warp.energy>0?game.warp.points+" PTS":"PORTAIL DE SECOURS"),w/2,588,15,gold,true);
                label(c,"RECORD   "+record+"     /     RANG   "+ranks[getPreferences(0).getInt("grade"+chosen,0)],w/2,277,16,blue,false);
                brush.setColor(0xf0143656);
                c.drawRoundRect(w/2-145,302,w/2+145,353,10,10,brush);
                label(c,"SECTEURS   •   "+chosen+"  ▾",w/2,335,17,white,true);
                if(highest>1) {
                    label(c,"‹",w/2-126,336,27,gold,true);
                    label(c,"›",w/2+126,336,27,gold,true);
                }
            } else {
                if(mode!=3) label(c,"P A U S E",w/2,280,25,gold,true);
                label(c,summary,w/2,324,16,blue,false);
            }
            brush.setColor(gold);
            c.drawRoundRect(w/2-145,363,w/2+145,427,9,9,brush);
            brush.setColor(0xff081223);
            brush.setTypeface(face);
            brush.setTextSize(22);
            c.drawText(mode==2 || suspended?"REPRENDRE":mode==0?"DÉCOLLER":"RÉESSAYER",w/2,403,brush);
            if(mode==2) label(c,"QUITTER VERS L’ACCUEIL",w/2,547,16,gold,true);
            if(mode>1) label(c,mode==2?"MENU MUSIQUE":"ACCUEIL",w/2,476,16,white,false);
            else {
                brush.setColor(0xb8071b34);
                c.drawRoundRect(w/2-181,437,w/2+181,487,12,12,brush);
                label(c,"‹",w/2-153,471,30,gold,true);
                label(c,"MUSIQUE",w/2,453,11,white,false);
                label(c,titles[selection],w/2,478,16,blue,false);
                label(c,"›",w/2+153,471,30,gold,true);
                label(c,leftHand?"Glisse à droite pour accélérer":"Glisse à gauche pour accélérer",w/2,525,17,white,false);
                label(c,leftHand?"Glisse à gauche pour viser et tirer":"Maintiens et glisse à droite pour viser et tirer",w/2,557,17,white,false);
            }
        }

        int system=-1;
        float orbitTime,parallaxX,parallaxY;
        final String[] regions={"ORÉE","ÉCLIPSE","ANNEAUX","ÉPAVES","HORIZON","SUPERNOVA"};

        void menuSky(Canvas c) {
            float t=orbitTime;
            float drift=28*(float)sin(t*.073+parallaxX*.0006);
            float lift=20*(float)cos(t*.061+parallaxY*.0007);
            brush.setColor(white);
            rect.set(drift-40,lift-35,w+drift+40,H+lift+35);
            c.drawBitmap(sky,null,rect,brush);
            for(int i=1;i<146;i++) {
                float depth=.012f*(i%5+1);
                float x=(w+(i*171.31f-(t*76+parallaxX)*depth)%w)%w;
                float y=(H+(i*i*79.7f-parallaxY*depth)%H)%H;
                brush.setColor(i%3==0?0xffaeeaff:white);
                brush.setAlpha((int)(86+50*sin(t*(1+i%3)+i)));
                c.drawCircle(x,y,.4f+depth*18,brush);
            }
        }

        // A cross-section in flight coordinates stays readable during banking.
        boolean flightRadar(Canvas c,Passage p) {
            Body gate=null,rock=null;
            for(int i=0;i<p.gates.size();i++) {
                Body o=p.gates.get(i);
                if(o.life<=0) continue;
                if(o.kind==0 && gate==null) gate=o;
                if(o.kind==1 && rock==null && o.life<=3) rock=o;
                if(gate!=null && (rock!=null || o.life>3)) break;
            }
            boolean danger=rock!=null && Passage.aligned(rock,p.x,p.y);
            float r=47;
            c.save();
            c.translate(w-168,w>=780?64:144);
            brush.setColor(0xe5020f21);
            c.drawCircle(0,0,r+3,brush);
            ring(c,0,0,r,hypot(p.x,p.y)>.75?colors[0]:0x99a5c9e8,2);
            brush.setColor(0x4568ebff);
            brush.setStrokeWidth(1);
            c.drawLine(-r,0,r,0,brush);
            c.drawLine(0,-r,0,r,brush);
            if(rock!=null) {
                brush.setColor(danger?0xffff5336:0x9fef593d);
                c.drawCircle(r*rock.x,r*rock.y,r*rock.r,brush);
            }
            if(gate!=null) ring(c,r*gate.x,r*gate.y,r*gate.r,
                Passage.aligned(gate,p.x,p.y)?0xff58ffac:gold,2.4f);
            c.translate(r*p.x,r*p.y);
            brush.setColor(0xff001426);
            c.drawCircle(0,0,6,brush);
            brush.setColor(white);
            c.drawCircle(0,0,3.8f,brush);
            ring(c,0,0,5.6f,blue,1.3f);
            c.restore();
            return danger;
        }

        void tunnelHud(Canvas c) {
            Passage p=game.warp;
            float t=p.time;
            if(mode==1 || since<.12f) {
                tunnelRenderer.submit(p);
                gpu.requestRender();
            }
            if(p.wall>.43f) c.drawColor(0x44ff381c);
            if(mode!=1) return;
            brush.setColor(0xdc041322);
            c.drawRoundRect(w/2-165,10,w/2+165,79,14,14,brush);
            c.drawRoundRect(20,14,202,79,14,14,brush);
            label(c,(game.practice?"ESSAI":"HYPERESPACE")+"    "+(int)ceil(20-t)+" s",w/2,39,20,white,true);
            label(c,p.rings+" / 18    •    "+p.points+" PTS",w/2,65,16,p.success>0?0xff58ffac:gold,true);
            label(c,"AVANCE",110,39,14,white,true);
            for(int i=0;i<5;i++) {
                brush.setColor(i>=p.energy?0x6655788b:p.energy<=2?colors[0]:blue);
                c.drawRoundRect(34+32*i,51,60+32*i,61,3,3,brush);
            }
            boolean danger=flightRadar(c,p);
            String hint=danger?"IMPACT   /   TIRE OU DÉVIE":t<3.2f?"VISE LE CENTRE   •   VERT = ALIGNÉ":
                t<5.4f?"MAINTIENS LE TIR POUR BRISER LES ROCHERS":p.success>0 && p.chain>1?"SÉRIE   ×"+p.chain:null;
            if(hint!=null) {
                brush.setColor(0xd4051225);
                c.drawRoundRect(w/2-201,546,w/2+201,589,12,12,brush);
                label(c,hint,w/2,574,16,danger?0xffff8862:white,true);
            }
            for(int i=0;i<2;i++) if(fingers[i]>=0) {
                ring(c,cx[i],cy[i],stickSize,0x7585dfff,2);
                brush.setColor(0x9aaefbff);
                c.drawCircle(cx[i]+dx[i]*stickSize,cy[i]+dy[i]*stickSize,16,brush);
            }
            if(p.energy<=2) {
                brush.setColor(Color.argb((int)(86+42*sin(16*t)),255,63,15));
                brush.setStrokeWidth(20);
                brush.setStyle(Paint.Style.STROKE);
                c.drawRect(0,0,w,H,brush);
                brush.setStyle(Paint.Style.FILL);
                label(c,"ONDE DE FEU PROCHE",w/2,104,15,colors[0],true);
            }
            brush.setColor(white);
            for(int i=0;i<2;i++) c.drawRect(w-64+11*i,24,w-58+11*i,46,brush);
        }

        protected void onDraw(Canvas c) {
            long now=System.nanoTime();
            float dt=min(.05f,(now-previous)*1e-9f);
            previous=now;
            time+=dt;
            since+=dt;
            if(mode==1) {
                if(game.slow>0) {
                    game.slow-=dt;
                    dt*=.42f;
                }
                int steps=max(1,(int)ceil(dt*120));
                for(int i=0;i<steps && game.hull>0;i++) game.update(dt/steps);
                if(game.duelDone || game.practice && !game.warp.active) change(0);
                if(!game.duel && game.sector>highest) {
                    highest=game.sector;
                    getPreferences(0).edit().putInt("highest",highest).apply();
                }
                if(game.hull==0) {
                    if(!game.duel) {
                        record=max(record,game.score);
                        getPreferences(0).edit().putInt("record",record).apply();
                    }
                    change(3);
                }
            }
            if(mode==3) game.effects(dt);
            announce();
            mix(dt);
            c.scale(scale,scale);
            if(mode!=2) orbitTime+=dt;
            if(mode==0) menuSky(c);
            if(mode!=0 && game.warp.active) tunnelHud(c);
            else if(mode!=0) {
                system=((game.recap>0?game.completed:game.sector)-1)/5%6;
                float sx=0,sy=0;
                if(mode==1) {
                    parallaxX+=game.ship.vx*dt;
                    parallaxY+=game.ship.vy*dt;
                    sx=game.shake*(float)sin(time*163);
                    sy=game.shake*(float)cos(time*143);
                }
                if(mode!=2 || since<.12f) {
                    tunnelRenderer.submitBattle(game,orbitTime,sx,sy,parallaxX,parallaxY);
                    gpu.requestRender();
                }
                c.save();
                c.translate(sx,sy);
                playfield(c);
                c.restore();
            }
            if(mode==1) {if(!game.warp.active) hud(c);}
            else if(mode!=3 || since>=1.25f) menu(c);
            postInvalidateOnAnimation();
        }
    }
}
