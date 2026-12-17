package fr.elotoha.caldera;

import static java.lang.Math.*;
import java.util.Arrays;

/** Static triangle meshes. Local coordinates are right, down, forward. */
final class TunnelMesh {
    static final int WALL=0, GATE=1, ROCK=2, SHIP=3, BOLT=4, SPARK=5, IRIS=6, AIM=7;
    static final int STRIDE=10;
    static final int DARK=0x203048, ALLOY=0x839bbc, PEARL=0xe6edf3, BRASS=0xf87917, ICE=0x57faff;
    private static final double TAU=2*PI;
    private float[] data=new float[4096];
    int size;
    private int color, material;
    final int[] start=new int[8], count=new int[8];

    TunnelMesh() {
        for(int i=0;i<start.length;i++) {
            start[i]=size/STRIDE;
            switch(i) {
                case WALL: wall(); break;
                case GATE: gate(); break;
                case ROCK: rock(); break;
                case SHIP: ship(); break;
                case BOLT: paint(0x83ffff,1); tube(0,0,-.17,.012,.09,.006,8); break;
                case SPARK: paint(0xff9a27,1); tube(0,0,-.5,.18,.5,.01,5); break;
                case AIM:
                    paint(ICE,1);
                    for(int j=0;j<4;j++) {
                        double a=j*PI/2;
                        band(a-.12,a+.12,.52,1,0,0);
                    }
                    tube(0,0,0,.135,.01,.135,8);
                    break;
                case IRIS: paint(PEARL,5); tube(0,0,13,1.3,13.1,1.3,48); break;
            }
            count[i]=size/STRIDE-start[i];
        }
    }

    float[] packed() {return Arrays.copyOf(data,size);}
    void paint(int rgb,int type) {color=rgb;material=type;}
    static float[] v(double x,double y,double z) {return new float[]{(float)x,(float)y,(float)z};}
    static float[] radial(double a,double r,double z) {return v(r*cos(a),r*sin(a),z);}
    void vertex(float[] p,float x,float y,float z) {
        if(size+STRIDE>data.length) data=Arrays.copyOf(data,data.length*2);
        for(float f:p) data[size++]=f;
        data[size++]=x;data[size++]=y;data[size++]=z;
        data[size++]=(color>>16&255)/255f;
        data[size++]=(color>>8&255)/255f;
        data[size++]=(color&255)/255f;
        data[size++]=material;
    }
    void tri(float[] a,float[] b,float[] c) {
        float u=b[0]-a[0],v=b[1]-a[1],w=b[2]-a[2];
        float i=c[0]-a[0],j=c[1]-a[1],k=c[2]-a[2];
        float x=v*k-w*j,y=w*i-u*k,z=u*j-v*i;
        float len=(float)sqrt(x*x+y*y+z*z);
        if(len<1e-10f) return;
        vertex(a,x/len,y/len,z/len);
        vertex(b,x/len,y/len,z/len);
        vertex(c,x/len,y/len,z/len);
    }
    void quad(float[] a,float[] b,float[] c,float[] d) {
        tri(a,b,c);tri(a,c,d);
    }
    void wall() {
        paint(DARK,2);
        for(int i=0;i<32;i++) for(int j=-8;j<53;j++) {
            double a=TAU*i/32,b=TAU*(i+1)/32,z=j*.25;
            double r=i%4==0?1.06:1.02,s=(i+1)%4==0?1.06:1.02;
            quad(radial(a,r,z),radial(b,s,z),radial(b,s,z+.25),radial(a,r,z+.25));
        }
    }
    void band(double a,double b,double r,double s,double z,double back) {
        quad(radial(a,r,z),radial(b,r,z),radial(b,s,back),radial(a,s,back));
    }
    void gate() {
        for(int i=0;i<96;i++) {
            double a=i*TAU/96,b=(i+1)*TAU/96;
            paint(0xffbb29,1); band(a,b,1,1.05,-.034,-.088);
            paint(0xffef99,1); band(a,b,1,1,-.034,.112);
            paint(i%8==0?ALLOY:DARK,0); band(a,b,1.05,1.16,-.088,-.076);
            paint(0xff7c0c,1); band(a,b,1.16,1.19,-.076,-.049);
            paint(BRASS,0);band(a,b,1.19,1.19,-.049,.12);
            paint(0xffda49,1);band(a,b,1,1.19,.12,.12);
            if(i%8<6) band(a,b,1.09,1.12,-.093,-.093);
            if(i%24==0) {
                paint(PEARL,1);
                tri(radial(a-.12,1.35,0),radial(a+.12,1.35,0),radial(a,1.18,-.05));
            }
        }
        // Transparent glow annuli, rendered after opaque geometry within the mesh.
        paint(0xff8c10,4);
        for(int i=0;i<96;i++) band(i*TAU/96,(i+1)*TAU/96,.72,1.42,-.10,-.10);
    }

    float[] stone(int i,int j) {
        double a=TAU*i/21+.16*(j%2),b=PI*(j/13.-.5);
        double x=cos(a)*cos(b),y=sin(b),z=sin(a)*cos(b);
        double r=.94+.085*sin(6*x+8*y)+.07*sin(8*z+3*y)+.054*cos(15*x-11*z);
        return v(x*r,y*r*.92,z*r);
    }
    void rock() {
        paint(0x66505a,3);
        for(int i=0;i<21;i++) for(int j=0;j<13;j++)
            quad(stone(i,j),stone(i+1,j),stone(i+1,j+1),stone(i,j+1));
    }

    void tube(double x,double y,double z,double r,double end,double tip,int sides) {
        for(int i=0;i<sides;i++) {
            double a=i*TAU/sides,b=(i+1)*TAU/sides;
            float[] p=v(x+cos(a)*r,y+sin(a)*r,z),q=v(x+cos(b)*r,y+sin(b)*r,z);
            float[] u=v(x+cos(a)*tip,y+sin(a)*tip,end),t=v(x+cos(b)*tip,y+sin(b)*tip,end);
            quad(p,q,t,u);
            tri(v(x,y,z),q,p);
            tri(v(x,y,end),u,t);
        }
    }
    void ship() {
        // Swept lifting body, segmented fairings, recessed canopy and twin engines.
        for(int side:new int[]{-1,1}) {
            float[] nose=v(0,0,.235),tip=v(.205*side,.02,-.088);
            float[] root=v(0,.026,-.10),spine=v(.043*side,-.043,-.063);
            float[] leading=v(.20*side,.018,-.028),ridge=v(.089*side,-.014,-.078);
            paint(PEARL,0);
            tri(nose,spine,leading);tri(nose,leading,root);
            paint(ALLOY,0);tri(spine,leading,ridge);tri(leading,root,tip);
            paint(DARK,0);tri(root,spine,tip);tri(root,spine,nose);
            paint(BRASS,0);tri(ridge,leading,tip);
            paint(PEARL,0);
            quad(v(.085*side,0,.024),ridge,v(.131*side,-.091,-.127),v(.125*side,-.084,-.085));
            paint(ICE,1);
            tube(.194*side,.016,-.097,.005,-.038,.004,6);
            double x=side*.067;
            paint(DARK,0);tube(x,0,-.108,.039,.096,.014,12);
            paint(PEARL,0);tube(x,0,-.071,.041,.08,.019,12);
            paint(BRASS,0);tube(x,0,-.096,.04,-.076,.042,12);
            paint(ALLOY,0);tube(x,0,-.114,.035,-.106,.037,12);
            paint(ICE,1);tube(x,0,-.118,.028,-.115,.028,16);
            paint(0xffffff,1);tube(x,0,-.120,.017,-.119,.017,16);
            paint(ICE,6);tube(x,0,-.121,.024,-.365,.001,14);
        }
        paint(ALLOY,0);tube(0,0,-.106,.046,.231,.005,8);
        paint(0x152546,0);tube(0,-.042,-.018,.032,.136,.004,10);
        paint(0xffa731,1);tube(0,-.014,-.11,.011,-.107,.011,8);
    }
}
