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
    MediaPlayer music, urgent;
    boolean rush;
    float blend;
    int voiceStream;
    long nextVoice;
    final java.util.ArrayDeque<Integer> announcements=new java.util.ArrayDeque<>();
    SoundPool pool;
    int[] sounds = new int[VOICE+names.length];
    boolean muted;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        muted = getPreferences(0).getBoolean("mute",false);
        AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build();
        pool = new SoundPool.Builder().setMaxStreams(14).setAudioAttributes(attrs).build();
        String[] clips = {"pulse","fracture","impact","alarm","voice0","voice1","voice2","voice3","voice4","voice5","voice6"};
        try {
            for(int i=0;i<clips.length;i++) try(AssetFileDescriptor fd=getAssets().openFd(clips[i]+".ogg")) {
                sounds[i] = pool.load(fd,1);
            }
            music=track(attrs,"orbit");
            urgent=track(attrs,"redline");
            view = new Flight();
            setContentView(view);
        } catch(IOException e) {
            throw new IllegalStateException(e);
        }
    }

    MediaPlayer track(AudioAttributes attrs,String name) throws IOException {
        try(AssetFileDescriptor fd=getAssets().openFd(name+".ogg")) {
            MediaPlayer player=new MediaPlayer();
            player.setAudioAttributes(attrs);
            player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
            player.prepare();
            player.setLooping(true);
            return player;
        }
    }

    void mix(float dt) {
        boolean danger=view.mode==1 && view.game.remaining<=20;
        if(danger!=rush) {
            rush=danger;
            if(rush) urgent.start();
            else music.start();
        }
        float target=rush?1:0;
        if(target!=blend) {
            blend=max(0,min(1,blend+(rush?dt:-dt)*1.6f));
            volume();
            if(blend==1) music.pause();
            if(blend==0) urgent.pause();
        }
        long now=android.os.SystemClock.uptimeMillis();
        if(view.mode==1 && !announcements.isEmpty() && now>=nextVoice) {
            voiceStream=pool.play(sounds[announcements.remove()],1,1,3,0,1.02f);
            nextVoice=now+1250;
        }
    }

    void volume() {
        float v = muted?0:view.mode==1?.72f:.36f;
        music.setVolume(v*(1-blend),v*(1-blend));
        urgent.setVolume(v*blend,v*blend);
    }

    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if(focus) getWindow().getDecorView().setSystemUiVisibility(5894);
        else if(view!=null) view.pause();
    }

    protected void onResume() {
        super.onResume();
        volume();
        music.start();
    }

    protected void onPause() {
        view.pause();
        music.pause();
        urgent.pause();
        pool.autoPause();
        super.onPause();
    }

    protected void onDestroy() {
        music.release();
        urgent.release();
        pool.release();
        super.onDestroy();
    }

    public void onBackPressed() {
        if(view.mode==1) view.pause();
        else if(view.mode!=0) view.change(0);
        else finish();
    }

    class Flight extends View {
        final int blue=0xff68ebff, gold=0xffffb85d, white=0xfff3f9ff;
        final int[] colors={0xffff763c,blue,gold,0xff85ffc1,0xffab9bff,0xffff827a,0xffa6ff79};
        final String[] symbols={"III","»","◈","+","M","P","▲"};
        final Paint brush = new Paint(7);
        final RectF rect = new RectF();
        final Bitmap sky, atlas;
        final Bitmap[] models=new Bitmap[3];
        final Rect frame=new Rect();
        final Path star=new Path();
        final ColorFilter[] tint={
            null,
            new ColorMatrixColorFilter(new float[]{
                .15f,.14f,.07f,0,0, .25f,.54f,.24f,0,8, .45f,.86f,.5f,0,34, 0,0,0,1,0}),
            new ColorMatrixColorFilter(new float[]{
                .55f,.81f,.32f,0,26, .34f,.58f,.21f,0,8, .08f,.18f,.04f,0,0, 0,0,0,1,0})
        };
        final ColorFilter crystal=new ColorMatrixColorFilter(new float[]{
            .54f,.36f,.25f,0,0, .28f,.47f,.23f,0,0, .26f,.39f,.39f,0,0, 0,0,0,1,0});
        final ColorFilter hit=new LightingColorFilter(0xffffff,0x765034);
        final Rect shipTile=new Rect(627,627,1254,1254);
        final Typeface face = Typeface.create("sans-serif-black",Typeface.ITALIC);
        final Typeface small = Typeface.create("sans-serif-medium",0);
        int mode, record=getPreferences(0).getInt("record",0);
        float scale, w, time, since;
        long previous;
        final float[] cx=new float[2], cy=new float[2], dx=new float[2], dy=new float[2];
        final int[] fingers={-1,-1};
        final Arena game = new Arena() {
            void sound(int id,float x,float pitch) {
                if(muted) return;
                if(id>=VOICE) {
                    announcements.add(id);
                    return;
                }
                float gain = id==FIRE?.15f:id==ALARM?.74f:.96f;
                float pan = x/width;
                pool.play(sounds[id],gain*(1-.5f*pan),gain*(.5f+.5f*pan),id==ALARM?2:1,0,pitch);
            }
        };

        Flight() throws IOException {
            super(Main.this);
            for(int i=0;i<3;i++) {
                try(java.io.InputStream input=getAssets().open("rock"+i+".webp")) {
                    models[i]=BitmapFactory.decodeStream(input);
                }
            }
            for(int i=0;i<14;i++) {
                double a=i*PI/7;
                float r=i%2==0?34:13;
                float x=r*(float)cos(a), y=r*(float)sin(a);
                if(i==0) star.moveTo(x,y);
                else star.lineTo(x,y);
            }
            star.close();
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
            else game.firing=false;
        }

        void change(int next) {
            if(next!=1) {
                announcements.clear();
                if(voiceStream!=0) pool.stop(voiceStream);
            }
            mode=next;
            since=0;
            release(0);
            release(1);
            volume();
        }

        void pause() {
            if(mode==1) change(2);
        }

        public boolean onTouchEvent(MotionEvent e) {
            int action=e.getActionMasked(), index=e.getActionIndex();
            int id=e.getPointerId(index);
            float x=e.getX(index)/scale, y=e.getY(index)/scale;
            if(action==MotionEvent.ACTION_CANCEL) {
                release(0);
                release(1);
            } else if(action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN) {
                if(y<78 && x>w-112) {
                    if(mode==1) pause();
                    else {
                        muted=!muted;
                        getPreferences(0).edit().putBoolean("mute",muted).apply();
                        volume();
                    }
                } else if(mode!=1) {
                    if(action==MotionEvent.ACTION_DOWN && since>.32f && abs(x-w/2)<162 && abs(y-395)<45) {
                        if(mode!=2) game.start();
                        change(1);
                    } else if(mode>1 && abs(x-w/2)<90 && abs(y-470)<28) change(0);
                } else {
                    int i=x<w/2?0:1;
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
                    dx[i]=a/max(55,length);
                    dy[i]=b/max(55,length);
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
            ColorFilter material=model==1 && kind==0?crystal:tint[kind];
            brush.setColorFilter(flash?hit:material);
            c.drawBitmap(models[model],frame,rect,brush);
            brush.setColorFilter(null);
        }

        void enemy(Canvas c,Body b,float x,float y) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(b.angle));
            brush.setColor(0x66ff2266);
            c.drawCircle(0,0,32,brush);
            brush.setColor(0xffff4278);
            c.drawPath(star,brush);
            c.scale(.72f,.72f);
            brush.setColor(white);
            c.drawPath(star,brush);
            brush.setColor(b.flash>0?white:0xff2b0825);
            c.drawCircle(0,0,11,brush);
            c.restore();
        }

        void hunter(Canvas c,Body b,float x,float y) {
            c.save();
            c.translate(x,y);
            boolean locked=game.chargeTime>=1.6f && game.chargeTime<2.35f;
            if(locked) {
                c.rotate((float)toDegrees(game.chargeAngle));
                brush.setColor(0xaaff6246);
                brush.setStrokeWidth(3);
                c.drawLine(48,0,360,0,brush);
                c.rotate(-(float)toDegrees(game.chargeAngle));
            }
            ring(c,0,0,46,locked?white:0xaaff5735,2);
            c.rotate((float)toDegrees(b.angle));
            c.scale(1.48f,1.48f);
            brush.setColor(locked?white:0xffff4c29);
            c.drawPath(star,brush);
            c.rotate(-2*(float)toDegrees(b.angle));
            c.scale(.82f,.82f);
            brush.setColor(gold);
            c.drawPath(star,brush);
            brush.setColor(0xff310e24);
            c.drawCircle(0,0,16,brush);
            brush.setColor(b.flash>0 || locked?white:0xffff4226);
            c.drawCircle(0,0,10,brush);
            c.restore();
            brush.setColor(0xdd240d20);
            c.drawRect(x-40,y-61,x+40,y-55,brush);
            brush.setColor(gold);
            c.drawRect(x-40,y-61,x-40+80f*b.hp/game.hunterHealth,y-55,brush);
        }

        void drawBody(Canvas c,Body b,boolean ship) {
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
                if(ship) fighter(c,px,py,r,b.angle+1.571f);
                else if(b==game.hunter) hunter(c,b,px,py);
                else if(b.kind==STAR) enemy(c,b,px,py);
                else asteroid(c,game.theme,b.kind,px,py,r,b.angle,b.flash>0);
            }
            if(!ship && b.protection>0) {
                ring(c,x,y,r*.9f,0x99ffffff,1.6f);
            }
        }

        void playfield(Canvas c) {
            Body ship=game.ship;
            for(Body b:game.rocks) drawBody(c,b,false);
            for(Body p:game.sparks) {
                brush.setColor(colors[p.kind]);
                brush.setAlpha(min(255,(int)(p.life*520)));
                brush.setStrokeWidth(p.r);
                c.drawLine(p.x,p.y,p.x-p.vx*.028f,p.y-p.vy*.028f,brush);
            }
            for(Body b:game.shots) {
                if(b.kind==PLASMA) {
                    brush.setColor(0x66ff4321);
                    c.drawCircle(b.x,b.y,17,brush);
                    brush.setColor(gold);
                    c.drawCircle(b.x,b.y,10,brush);
                    brush.setColor(white);
                    c.drawCircle(b.x,b.y,6,brush);
                    continue;
                }
                if(b.kind==MISSILE) {
                    brush.setColor(colors[MISSILE]);
                    brush.setStrokeWidth(3);
                    c.drawLine(b.x,b.y,b.x-b.vx*.085f,b.y-b.vy*.085f,brush);
                    brush.setColor(white);
                    brush.setStrokeWidth(6);
                    c.drawLine(b.x,b.y,b.x-b.vx*.028f,b.y-b.vy*.028f,brush);
                    continue;
                }
                brush.setColor(0x6872eaff);
                brush.setStrokeWidth(9);
                c.drawLine(b.x,b.y,b.x-b.vx*.023f,b.y-b.vy*.023f,brush);
                brush.setColor(white);
                brush.setStrokeWidth(3);
                c.drawLine(b.x,b.y,b.x-b.vx*.023f,b.y-b.vy*.023f,brush);
            }
            for(Body p:game.items) {
                if(p.life<2 && sin(time*30)<0) continue;
                brush.setColor(0xea091a31);
                c.drawCircle(p.x,p.y,19,brush);
                ring(c,p.x,p.y,21+2*(float)sin(time*6),colors[p.kind],2);
                label(c,symbols[p.kind],p.x,p.y+7,20,colors[p.kind],true);
            }
            if(game.hull>0) {
                float tail=18+7*(float)sin(time*51);
                brush.setColor(0x993fdfff);
                brush.setStrokeWidth(7);
                c.drawLine(ship.x,ship.y,ship.x-game.thrustX*tail*2,ship.y-game.thrustY*tail*2,brush);
                drawBody(c,ship,true);
                if(game.power[2]>0 || game.grace>0)
                    ring(c,ship.x,ship.y,41+2*(float)sin(time*9),game.power[2]>0?gold:blue,2);
            }
        }

        void hud(Canvas c) {
            brush.setColor(0xb90a162c);
            c.drawRoundRect(34,21,202,41,7,7,brush);
            brush.setColor(game.hull<=1?colors[0]:blue);
            c.drawRoundRect(37,24,37+32.4f*game.hull,38,5,5,brush);
            label(c,"COQUE  "+game.hull+"/5    M "+game.engine,118,62,13,white,false);
            label(c,themes[game.theme]+"  "+game.sector,118,84,14,gold,false);
            if(game.remaining==0)
                label(c,game.hunter==null?"PROLONGATION":"TRAQUEUR",w/2,40,20,colors[0],true);
            else label(c,""+(int)ceil(game.remaining)+" s",w/2,43,33,game.remaining<=10?colors[0]:white,true);
            label(c,""+game.score+(game.comboTime>0?"   ×"+game.combo:""),w/2,68,16,gold,true);
            if(game.remaining>0 && game.remaining<=1.5f)
                label(c,"ALERTE   /   TRAQUEUR",w/2,163,26,colors[0],true);
            if(game.banner>0) label(c,game.incoming?"SECTEUR  "+game.sector+"   /   "+themes[game.theme]:"ALERTE   /   ÉTOILE",
                w/2,163,28,game.incoming?white:colors[0],true);
            int row=0;
            for(int i=0;i<names.length;i++) if(game.power[i]>0 && i!=MOTOR)
                label(c,names[i]+(i==3?"":"  "+(int)ceil(game.power[i])),w-184,40+24*row++,15,colors[i],false);
            brush.setColor(white);
            for(int i=0;i<2;i++) c.drawRect(w-64+11*i,24,w-58+11*i,46,brush);
            for(int i=0;i<2;i++) {
                boolean active=fingers[i]>=0;
                float x=active?cx[i]:i==0?125:w-125, y=active?cy[i]:481;
                ring(c,x,y,58,0x75b9e8ff,1.8f);
                brush.setColor(active?0x995deaff:0x40b9e8ff);
                c.drawCircle(x+dx[i]*51,y+dy[i]*51,22,brush);
                if(!active) label(c,i==0?"POUSSÉE":"TIR",x,568,13,white,false);
            }
        }

        void menu(Canvas c) {
            if(mode==0) {
                asteroid(c,0,0,.063f*w,170,174,time*.064f,false);
                asteroid(c,1,1,.91f*w,477,141,-time*.095f,false);
                asteroid(c,2,2,.8f*w,97,46,time*.15f,false);
                fighter(c,w/2,112+5*(float)sin(time*2),49,.32f);
            } else c.drawColor(0xb2040919);
            label(c,muted?"SON  ×":"SON  +",w-64,43,15,white,false);
            label(c,mode==0?"C A L D E R A":mode==2?"PAUSE":"IMPACT",w/2,259,
                  mode==0?min(88,w*.078f):min(79,w*.084f),white,true);
            label(c,mode==0?"RECORD   "+record:"SECTEUR   "+game.sector+"     /     SCORE   "+game.score,
                  w/2,308,18,blue,false);
            brush.setColor(gold);
            c.drawRoundRect(w/2-145,363,w/2+145,427,9,9,brush);
            brush.setColor(0xff081223);
            brush.setTypeface(face);
            brush.setTextSize(22);
            c.drawText(mode==0?"DÉCOLLER":mode==2?"REPRENDRE":"REJOUER",w/2,403,brush);
            if(mode>1) label(c,"ACCUEIL",w/2,476,16,white,false);
            else {
                label(c,"Glisse à gauche pour accélérer",w/2,503,17,white,false);
                label(c,"Maintiens et glisse à droite pour viser et tirer",w/2,536,17,white,false);
            }
        }

        protected void onDraw(Canvas c) {
            long now=System.nanoTime();
            float dt=min(.05f,(now-previous)*1e-9f);
            previous=now;
            time+=dt;
            since+=dt;
            if(mode==1) {
                int steps=max(1,(int)ceil(dt*120));
                for(int i=0;i<steps && game.hull>0;i++) game.update(dt/steps);
                if(game.hull==0) {
                    record=max(record,game.score);
                    getPreferences(0).edit().putInt("record",record).apply();
                    change(3);
                }
            }
            mix(dt);
            c.scale(scale,scale);
            rect.set(-10,-10,w+10,H+10);
            brush.setColor(white);
            c.drawBitmap(sky,null,rect,brush);
            for(int i=1;i<124;i++) {
                brush.setColor(i%3==0?0x88aeeaff:0x60ffffff);
                c.drawCircle((w+i*171.31f-time*(1+i%6)%w)%w,i*i*79.7f%H,i%4*.43f,brush);
            }
            if(mode!=0) {
                c.drawColor(0x3500091f);
                c.save();
                if(mode==1) c.translate(game.shake*(float)sin(time*163),game.shake*(float)cos(time*143));
                playfield(c);
                c.restore();
            }
            if(mode==1) hud(c);
            else menu(c);
            postInvalidateOnAnimation();
        }
    }
}
