// Orthographic ray tracer for a cleaved, truncated diamond crystal.
// Build and pack the RGBA frames with diamond.py.
#include <algorithm>
#include <cmath>
#include <cstdio>
#include <vector>
using namespace std;
struct Vec {
    double x,y,z;
    Vec operator+(Vec b)const{return {x+b.x,y+b.y,z+b.z};}
    Vec operator-(Vec b)const{return {x-b.x,y-b.y,z-b.z};}
    Vec operator*(double k)const{return {x*k,y*k,z*k};}
    double dot(Vec b)const{return x*b.x+y*b.y+z*b.z;}
    Vec unit()const{return *this*(1/sqrt(dot(*this)));}
    Vec yaw(double a)const{return {x*cos(a)-z*sin(a),y,x*sin(a)+z*cos(a)};}
    Vec roll(double a)const{return {x*cos(a)-y*sin(a),x*sin(a)+y*cos(a),z};}
};
struct Plane { Vec n; double h; };
vector<Plane> mesh;
void crystal(){
    for(double i:{-1.,1.}){
        mesh.push_back({{i,0,0},.80+.05*i});
        mesh.push_back({{0,i,0},.91+.06*i});
        mesh.push_back({{0,0,i},.78-.04*i});
        for(double j:{-1.,1.}){
            mesh.push_back({Vec{i,j,0}.unit(),.793+.022*j});
            mesh.push_back({Vec{0,i,j}.unit(),.776-.025*j});
            mesh.push_back({Vec{i,0,j}.unit(),.707+.019*i});
            for(double k:{-1.,1.}){
                mesh.push_back({Vec{i,.88*j,1.08*k}.unit(),.717+.025*i*j*k});
                mesh.push_back({Vec{i,.45*j,1.85*k}.unit(),.773+.03*j});
                mesh.push_back({Vec{1.7*i,.8*j,.42*k}.unit(),.787-.04*k});
                mesh.push_back({Vec{.52*i,1.6*j,k}.unit(),.823+.024*i});
            }
        }
    }
}
unsigned char sky[512*1024*3];
double light(Vec d,int c){
    // Environment map plus soft luminous bands and stellar highlights.
    int u=int(512+162.97*atan2(d.z,d.x))&1023;
    int v=clamp(int(256+162.97*asin(clamp(d.y,-1.,1.))),0,511);
    double a=sky[3*(v*1024+u)+c]/255.;
    double cyan[]={.10,1.08,2.1}, lilac[]={1.35,.27,2.15}, ice[]={.37,.64,1.};
    double strip=d.y+.42*d.x-.28*d.z;
    double key=max(0.,d.dot(Vec{-.62,-.69,-.38}.unit()));
    double rim=max(0.,d.dot(Vec{.72,.14,.68}.unit()));
    return a*a*3+ice[c]*(.009+.07*(1-d.y))+
        cyan[c]*exp(-90*(strip-.4)*(strip-.4))+
        lilac[c]*exp(-130*(strip+.76)*(strip+.76))+
        4*exp(-1900*(strip+.32)*(strip+.32))+
        6*pow(key,12)+48*pow(key,170)+9*pow(rim,24);
}
// Exact unpolarized Fresnel reflectance, including total internal reflection.
double fresnel(double a,double b,double n){
    double s=(a-n*b)/(a+n*b),p=(n*a-b)/(n*a+b);
    return (s*s+p*p)*.5;
}
double trace(Vec p,Vec d,Vec normal,int c,const vector<Plane>& faces){
    const double index[]={2.407,2.417,2.439}, absorption[]={.28,.116,.055};
    double n=index[c],a=-normal.dot(d), b=sqrt(1-(1-a*a)/(n*n));
    double f=fresnel(a,b,n);
    double sum=f*light(d+normal*(2*a),c), weight=1-f;
    d=d*(1/n)+normal*(a/n-b);
    for(int bounce=0;bounce<12 && weight>.008;bounce++){
        double t=1e8;
        Vec m{};
        for(auto& face:faces){
            double proj=face.n.dot(d);
            if(proj<=0) continue;
            double gap=face.h-face.n.dot(p);
            if(gap<t*proj){t=gap/proj;m=face.n;}
        }
        p=p+d*t;
        weight*=exp(-t*absorption[c]);
        double cosIn=d.dot(m), k=1-n*n*(1-cosIn*cosIn);
        if(k>0){
            double cosOut=sqrt(k), reflect=fresnel(cosOut,cosIn,n);
            sum+=weight*(1-reflect)*light(d*n+m*(cosOut-n*cosIn),c);
            weight*=reflect;
        }
        d=d-m*(2*cosIn);
    }
    return sum+.06*weight;
}
int main(int argc,char**argv){
    if(fread(sky,1,sizeof sky,stdin)!=sizeof sky) return 1;
    crystal();
    const int size=224, samples=argc>1?atoi(argv[1]):2;
    for(int frame=0;frame<64;frame++){
        auto faces=mesh;
        double angle=frame*M_PI/32;
        for(auto& face:faces)
            face.n=face.n.roll(.43).yaw(angle).roll(-.53+.17*sin(angle));
        unsigned char pixels[size][size][4]={};
        #pragma omp parallel for schedule(dynamic)
        for(int y=0;y<size;y++) for(int x=0;x<size;x++){
            double rgb[3]={}, alpha=0;
            for(int j=0;j<samples;j++) for(int i=0;i<samples;i++){
                Vec p{(x+(i+.5)/samples-112)/104,(y+(j+.5)/samples-112)/104,0};
                double near=-10,far=10,second=-10;
                Vec normal{};
                for(auto& face:faces){
                    double gap=face.h-face.n.dot(p);
                    if(abs(face.n.z)<1e-10){
                        if(gap<0){near=far;break;}
                        continue;
                    }
                    double z=gap/face.n.z;
                    if(face.n.z>0) far=min(far,z);
                    else if(z>near){second=near; near=z;normal=face.n;}
                    else second=max(second,z);
                }
                if(near>=far) continue;
                p.z=near;
                double glint=1.05*exp(-135*(near-second))+.7*exp(-25*(far-near));
                double opacity=.76+.23*(1-abs(normal.z))+.22*glint;
                double values[3];
                for(int c=0;c<3;c++){
                    double linear=trace(p,{0,0,1},normal,c,faces)+glint;
                    values[c]=pow(linear/(.42+linear),.65);
                    opacity=max(opacity,values[c]);
                }
                opacity=min(1.,opacity);
                alpha+=opacity;
                for(int c=0;c<3;c++) rgb[c]+=values[c]*opacity;
            }
            if(alpha>0){
                for(int c=0;c<3;c++) pixels[y][x][c]=round(255*rgb[c]/alpha);
                pixels[y][x][3]=round(255*alpha/(samples*samples));
            }
        }
        fwrite(pixels,1,sizeof pixels,stdout);
    }
}
