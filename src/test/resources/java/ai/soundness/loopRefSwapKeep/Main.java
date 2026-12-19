public class Main {
    public static void main(String[] args) {
        B a=new B();
        B b=new B();
        B k=a;
        for(int i=0;i<args.length;i++){
            B t=a;
            a=b;
            b=t;
        }
        a.v=1;
        if(k.v==0){
            System.out.println("MARK1");
        }
        if(k.v==1){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
