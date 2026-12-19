public class Main {
    public static void main(String[] args) {
        B a=new B();
        B b=null;
        if(args.length>0){
            b=a;
        }
        if(b!=null){
            b.v=4;
        }
        if(a.v==4){
            System.out.println("MARK1");
        }
        if(a.v==0){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
