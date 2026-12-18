package fr.elotoha.caldera;

class SingularityTest extends Arena {
    int awards;
    void award(int level,int rating) {awards++;}
    void exercise() {
        width=1200;
        for(int level:new int[]{6,24,36,54}) {
            start(level);
            banner=0;
            update(.008f);
            assert rocks.stream().filter(b->b.singularity).count()==1;
        }
        startChallenge(6);
        banner=0;
        update(.008f);
        Body hole=rocks.get(0);
        hole.entering=false;hole.x=1080;hole.y=300;
        ship.x=20;ship.y=300;
        gravity(.1f);
        assert ship.vx< -15 && ship.vy==0;
        float large=ship.vx;
        ship.vx=0;
        float r=hole.r;
        hole.r=29;
        gravity(.1f);
        assert ship.vx<0 && ship.vx>large*.1f;
        hole.r=r;
        hole.flash=1;
        BattleFrame f=new BattleFrame(),copy=new BattleFrame();
        f.capture(this,0,0,0,0,0);
        copy.copy(f);
        assert copy.wellCount==1 && copy.wells[2]==r;
        boolean black=false;
        for(int i=0;i<copy.solid;i+=BattleFrame.STEP)
            if(copy.calls[i+8]==-10) {black=true;assert copy.calls[i+9]==0;}
        assert black;
        destroy(hole);
        assert rocks.stream().filter(b->b.singularity).count()==2;
        rocks.clear();
        update(.01f);
        assert duel && awards==0 && completed==6;
        for(int n=0;n<325;n++) update(.00833f);
        assert duelDone;
        start(1);
        assert !duel && !duelDone && !abyss();
    }
    public static void main(String[] args) {
        new SingularityTest().exercise();
        for(int h=1;h<=555;h++) {
            int n=checkpointCount(h);
            assert checkpoint(h,0)==1 && checkpoint(h,n-1)==h;
            for(int i=1;i<n;i++) {
                assert checkpoint(h,i)>checkpoint(h,i-1);
                assert i==n-1 || checkpoint(h,i)==10*i;
            }
        }
        SingularityTest g=new SingularityTest();
        g.width=1100;
        g.train(20);
        Passage p=new Passage();p.begin(20);
        assert g.practice && g.warp.active && g.warp.gates.get(0).x==p.gates.get(0).x;
    }
}
