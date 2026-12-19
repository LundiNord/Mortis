public class Main {
    static void nop(){
    }
    public static void main(String[] args) {
        B b=new B();
        if(args.length>0){
            nop();
        }else{
            b.inc();
        }
        if(b.v==1){
            System.out.println("MARK1");
        }
        if(b.v==0){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
