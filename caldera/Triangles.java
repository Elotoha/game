package fr.elotoha.caldera;

import static java.lang.Math.*;
import java.util.Arrays;

abstract class Triangles {
    static final int STRIDE=10;
    static final int DARK=0x203048, ALLOY=0x839bbc, PEARL=0xe6edf3, BRASS=0xf87917, ICE=0x57faff;
    static final double TAU=2*PI;
    private float[] data=new float[4096];
    int size;
    private int color, material;
    final int[] start, count;
    Triangles(int meshes) {
        start=new int[meshes];
        count=new int[meshes];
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
}
