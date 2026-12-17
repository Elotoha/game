package fr.elotoha.caldera;


class BattleTest extends Arena {
    void run() {
        BattleMesh mesh=new BattleMesh();
        for(float f:mesh.packed()) assert Float.isFinite(f);
        for(int n:mesh.count) assert n>0 && n%3==0;
        BattleFrame f=new BattleFrame(),snapshot=new BattleFrame();
        width=1200;
        for(int level:new int[]{1,2,3,8}) {
            start(level);
            Body rock=new Body();
            rock.kind=theme==DIAMOND?DIAMOND:0;
            rock.x=400;rock.y=300;
            rock(rock,95);
            f.capture(this,0,0,0,0,0);
            snapshot.copy(f);
            rock.hp=1;
            f.capture(this,0,0,0,0,0);
            // Damage does not create visible cracks or change the material.
            assert f.end==snapshot.end;
            for(int i=0;i<f.end;i++) assert f.calls[i]==snapshot.calls[i];
            destroy(rock);
            f.capture(this,0,0,0,0,0);
            assert f.lit>0 && f.end>f.solid;
            int pieces=0;
            for(int i=0;i<f.solid;i+=BattleFrame.STEP) {
                int id=(int)f.calls[i]-theme*9;
                if(id>=1 && id<=8) pieces|=1<<(id-1);
            }
            assert pieces==255 && snapshot.end<f.end;
        }
        start(25);banner=0;update(.008f);
        f.capture(this,0,0,0,0,0);
        assert f.solid>=56*BattleFrame.STEP;
        for(int i=0;i<f.end;i++) assert Float.isFinite(f.calls[i]);
    }
    public static void main(String[] args) {new BattleTest().run();}
}
