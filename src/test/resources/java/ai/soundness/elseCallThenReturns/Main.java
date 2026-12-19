public class Main {
    static int f(B b,int k){
        if(k>0){
            b.v=3;
            return 1;
        }else{
            b.inc();
        }
        return b.v+1;
    }
    public static void main(String[] args) {
        B b=new B();
        int r=f(b,args.length);
        if(r==1&&b.v==3){
            System.out.println("MARK1");
        }
        if(r==2&&b.v==1){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
