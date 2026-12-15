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
    MediaPlayer music;
    SoundPool pool;
    int[] sounds = new int[4];
    boolean muted;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        muted = getPreferences(0).getBoolean("mute",false);
        AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build();
        pool = new SoundPool.Builder().setMaxStreams(14).setAudioAttributes(attrs).build();
        String[] clips = {"pulse","fracture","impact","charge"};
        try {
            for(int i=0;i<4;i++) try(AssetFileDescriptor fd=getAssets().openFd(clips[i]+".ogg")) {
                sounds[i] = pool.load(fd,1);
            }
            try(AssetFileDescriptor fd=getAssets().openFd("orbit.ogg")) {
                music = new MediaPlayer();
                music.setAudioAttributes(attrs);
                music.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
                music.prepare();
                music.setLooping(true);
            }
            view = new Flight();
            setContentView(view);
        } catch(IOException e) {
            throw new IllegalStateException(e);
        }
    }

    void volume() {
        float v = muted?0:view.mode==1?.72f:.36f;
        music.setVolume(v,v);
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
        pool.autoPause();
        super.onPause();
    }

    protected void onDestroy() {
        music.release();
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
        final int[] colors={0xffff763c,blue,gold,0xff85ffc1};
        final String[] symbols={"III","»","◈","+"};
        final Paint brush = new Paint(7);
        final RectF rect = new RectF();
        final Bitmap sky, atlas;
        final Rect[] tiles = new Rect[4];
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
                float gain = id==FIRE?.19f:id==HIT?.96f:.64f;
                float pan = x/width;
                pool.play(sounds[id],gain*(1-.5f*pan),gain*(.5f+.5f*pan),1,0,pitch);
            }
        };

        Flight() throws IOException {
            super(Main.this);
            sky=BitmapFactory.decodeStream(getAssets().open("sky.jpg"));
            atlas=BitmapFactory.decodeStream(getAssets().open("atlas.png"));
            for(int i=0;i<4;i++) {
                int x=i%2*627, y=i/2*627;
                tiles[i]=new Rect(x,y,x+627,y+627);
            }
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
                    } else if(length>5) game.ship.angle=(float)atan2(b,a);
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

        void sprite(Canvas c,int tile,float x,float y,float r,float radians,boolean flash) {
            c.save();
            c.translate(x,y);
            c.rotate((float)toDegrees(radians));
            rect.set(-r,-r,r,r);
            brush.setColor(white);
            c.drawBitmap(atlas,tiles[tile],rect,brush);
            if(flash) {
                brush.setColorFilter(new LightingColorFilter(0xffffff,0x765034));
                c.drawBitmap(atlas,tiles[tile],rect,brush);
                brush.setColorFilter(null);
            }
            c.restore();
        }

        void drawBody(Canvas c,Body b,boolean ship) {
            float r=ship?25:b.r;
            float x=(b.x+w)%w, y=(b.y+H)%H;
            float ox=x<r?w:x>w-r?-w:0, oy=y<r?H:y>H-r?-H:0;
            for(int i=0;i<=(ox==0?0:1);i++) for(int j=0;j<=(oy==0?0:1);j++) {
                sprite(c,ship?3:b.kind,x+i*ox,y+j*oy,r,ship?b.angle+1.571f:b.angle,b.flash>0);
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
                    ring(c,ship.x,ship.y,33+2*(float)sin(time*9),game.power[2]>0?gold:blue,2);
            }
        }

        void hud(Canvas c) {
            for(int i=0;i<5;i++) {
                brush.setColor(i<game.hull?game.hull==1?colors[0]:blue:0x50ffffff);
                c.drawRoundRect(38+i*29,28,63+i*29,38,3,3,brush);
            }
            label(c,"SECTEUR  "+game.sector,105,64,14,white,false);
            label(c,""+game.score,w/2,44,32,white,true);
            if(game.comboTime>0) label(c,"× "+game.combo,w/2,70,17,gold,true);
            if(game.banner>0) label(c,"SECTEUR  "+game.sector,w/2,163,32,white,true);
            int row=0;
            for(int i=0;i<4;i++) if(game.power[i]>0)
                label(c,names[i]+(i==3?"":"  "+(int)ceil(game.power[i])),w-164,40+24*row++,15,colors[i],false);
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
                sprite(c,0,.063f*w,170,174,time*.064f,false);
                sprite(c,1,.91f*w,477,141,-time*.095f,false);
                sprite(c,2,.8f*w,97,46,time*.15f,false);
                sprite(c,3,w/2,112+5*(float)sin(time*2),49,.32f,false);
            } else c.drawColor(0xb2040919);
            label(c,muted?"SON  ×":"SON  +",w-64,43,15,white,false);
            label(c,mode==0?"C A L D E R A":mode==2?"PAUSE":"IMPACT",w/2,259,
                  mode==0?min(88,w*.078f):79,white,true);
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
