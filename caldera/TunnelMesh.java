package fr.elotoha.caldera;

import static java.lang.Math.*;

/** Static triangle meshes. Local coordinates are right, down, forward. */
final class TunnelMesh extends Triangles {
    static final int WALL=0, GATE=1, ROCK=2, SHIP=5, BOLT=6, SPARK=7, IRIS=8, AIM=9, BRACE=10;
    TunnelMesh() {
        super(11);
        for(int i=0;i<start.length;i++) {
            start[i]=size/STRIDE;
            switch(i) {
                case WALL: wall(); break;
                case BRACE: brace(); break;
                case GATE: gate(); break;
                case ROCK: case ROCK+1: case ROCK+2: rock(i-ROCK); break;
                case SHIP: ship(); break;
                case BOLT: paint(0x83ffff,1); tube(0,0,-.17,.012,.09,.006,8); break;
                case SPARK: paint(0xff9a27,1); tube(0,0,-.5,.18,.5,.01,5); break;
                case AIM:
                    for(int j=0;j<4;j++) {
                        double a=j*PI/2;
                        paint(0x051626,9);
                        band(a-.22,a+.22,.47,1.08,0,0);
                        paint(ICE,1);
                        band(a-.115,a+.115,.55,1,-.002,-.002);
                        for(int k=0;k<8;k++) {
                            double angle=a+.3+.12*k;
                            paint(0x051626,9);
                            band(angle,angle+.12,.49,.73,0,0);
                            paint(PEARL,1);
                            band(angle,angle+.12,.56,.67,-.002,-.002);
                        }
                    }
                    paint(0x051626,9);tube(0,0,0,.225,.01,.225,12);
                    paint(PEARL,1);tube(0,0,-.002,.125,0,.125,12);
                    break;
                case IRIS: paint(PEARL,5); tube(0,0,13,1.3,13.1,1.3,48); break;
            }
            count[i]=size/STRIDE-start[i];
        }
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
    void brace() {
        for(int i=0;i<64;i++) {
            double a=TAU*i/64,b=TAU*(i+1)/64;
            paint(0x233349,8);band(a,b,1.08,.98,-.10,-.04);
            paint(0x0d1523,8);band(a,b,.98,.98,-.04,.08);
            paint(0x3e5770,8);band(a,b,.98,1.08,.08,.14);
            if(i%8==0 || i%8==7) {
                paint(0x599ed0,8);band(a,b,.977,.977,-.028,.002);
            }
            if(i%4==2) {
                paint(0x62768b,8);band(a+.014,b-.014,.94,1.06,-.07,-.12);
                paint(0x152434,8);band(a+.014,b-.014,.94,.94,-.07,.05);
                paint(0xff9b54,8);band(a+.026,b-.026,.937,.937,-.05,-.015);
            }
        }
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

    // A continuous radial displacement on each octant avoids a seam at the poles.
    float[] stone(int oct,int i,int j,int n,int form) {
        double x=i,y=j,z=n-i-j;
        double l=sqrt(x*x+y*y+z*z);
        x/=l;y/=l;z/=l;
        if((oct&1)>0) x=-x;
        if((oct&2)>0) y=-y;
        if((oct&4)>0) z=-z;
        double r=.92+.13*sin(3*x+4*z+form)*cos(3*y-1.6*form)
                +.076*cos(7*y-4*x+z+form)*sin(6*z+form)
                +.042*sin(16*x+13*y+form)*cos(14*z)+.02*sin(29*x-32*y+36*z);
        // Shallow bowls with raised lips carved into the actual surface.
        for(int pit=0;pit<7;pit++) {
            double a=pit*2.4+form,b=(pit-3)*.295;
            double dot=x*cos(a)*cos(b)+y*sin(b)+z*sin(a)*cos(b);
            double d=sqrt(max(0,2-2*dot))/(.22+.07*(pit%3));
            r+=.057*exp(-22*(d-1)*(d-1))-.19*exp(-2.2*d*d);
        }
        return v(x*r*(form==1?.79:1.04),y*r*(form==2?.82:1.),z*r);
    }
    void rock(int form) {
        paint(0x986346,3);
        int n=19;
        for(int oct=0;oct<8;oct++) {
            float[][][] p=new float[n+1][n+1][];
            for(int i=0;i<=n;i++) for(int j=0;j<=n-i;j++) p[i][j]=stone(oct,i,j,n,form);
            for(int i=0;i<n;i++) for(int j=0;j<n-i;j++) {
                tri(p[i][j],p[i+1][j],p[i][j+1]);
                if(i+j+1<n) tri(p[i+1][j+1],p[i][j+1],p[i+1][j]);
            }
        }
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
            // Raised fins, split wing panels and a luminous navigation strip.
            float[] fin=v(.122*side,-.098,-.127),heel=v(.147*side,-.006,-.104);
            paint(ALLOY,0);tri(fin,heel,ridge);
            paint(BRASS,0);tri(fin,heel,v(.133*side,-.024,-.078));
            paint(ICE,1);
            tri(fin,v(.116*side,-.075,-.12),v(.123*side,-.074,-.118));
            quad(v(.097*side,-.018,.034),v(.189*side,.011,-.038),
                 v(.188*side,.009,-.047),v(.096*side,-.018,.023));
            tube(.194*side,.016,-.097,.005,-.038,.004,6);
            double x=side*.067;
            paint(DARK,0);tube(x,0,-.108,.039,.096,.014,12);
            paint(PEARL,0);tube(x,0,-.071,.041,.08,.019,12);
            paint(BRASS,0);tube(x,0,-.096,.04,-.076,.042,12);
            paint(ALLOY,0);tube(x,0,-.114,.035,-.106,.037,12);
            paint(DARK,0);tube(x,0,-.119,.032,-.114,.035,16);
            for(int j=0;j<12;j++) {
                double a=TAU*j/12;
                paint(j%3==0?BRASS:ALLOY,0);
                tube(x+.035*cos(a),.035*sin(a),-.121,.0038,-.091,.004,5);
            }
            paint(ICE,1);tube(x,0,-.122,.028,-.115,.028,16);
            paint(0xffffff,1);tube(x,0,-.124,.017,-.122,.017,16);
            paint(ICE,6);tube(x,0,-.125,.024,-.312,.001,14);
            paint(ICE,7);
            quad(v(x-.069,-.069,-.131),v(x+.069,-.069,-.131),
                 v(x+.069,.069,-.131),v(x-.069,.069,-.131));
        }
        paint(ALLOY,0);tube(0,0,-.106,.046,.231,.005,8);
        paint(0x142641,0);tube(0,-.042,-.018,.033,.146,.004,12);
        paint(0x137cb9,0);tube(0,-.054,-.01,.026,.113,.008,12);
        paint(ALLOY,0);tube(0,-.054,.021,.025,.025,.025,12);
        paint(DARK,0);tube(0,-.045,-.080,.025,-.02,.03,10);
        paint(BRASS,0);tube(0,-.045,-.084,.018,-.08,.021,10);
        paint(0xffd26b,1);tube(0,-.045,-.086,.01,-.084,.01,10);
        for(int side:new int[]{-1,1}) {
            double x=.067*side;
            for(int j=0;j<3;j++) {
                paint(j==0?BRASS:DARK,0);
                double z=-.053+j*.026;
                tube(x,0,z,.041-j*.004,z+.008,.041-j*.004,12);
            }
            paint(0xd54718,0);
            tri(v(side*.177,.003,-.036),v(side*.147,-.008,-.064),v(side*.038,-.012,.154));
        }
        paint(0xffa731,1);tube(0,-.014,-.11,.011,-.107,.011,8);
    }
}
