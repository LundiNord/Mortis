public class Main {
    public static void main(String[] args) {
        B a=new B();
        B b=new B();
        for(int i=0;i<args.length;i++){
            B t=a;
            a=b;
            b=t;
        }
        a.v=1;
        b.v=2;
        B c=a;
        if(c.v==1){
            System.out.println("MARK1");
        }
        if(a.v==1&&b.v==2){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
