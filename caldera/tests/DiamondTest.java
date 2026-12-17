package fr.elotoha.caldera;

class DiamondTest extends Arena {
    void check(int level) {
        width=1150;
        start(level);
        banner=.001f;
        update(.008f);
        assert rocks.size()==1 && theme==DIAMOND;
        assert remaining>58 && power[NOVA]>19 && power[MISSILE]>8;
        int total=0, count=0;
        while(!rocks.isEmpty()) {
            Body b=rocks.get(0);
            assert b.kind==DIAMOND;
            Body gold=new Body();
            gold.kind=2;
            rock(gold,b.r);
            rocks.remove(gold);
            assert b.maxHp==4*gold.maxHp;
            total+=b.hp;
            count++;
            destroy(b);
        }
        assert count==7 && total==832;
        for(Body chip:debris) assert chip.texture==DIAMOND;
        update(.01f);
        assert sector==level+1 && theme!=DIAMOND;
    }
    public static void main(String[] args) {
        new DiamondTest().check(8);
        new DiamondTest().check(18);
    }
}
