public class Main {
    public static void main(String[] args) {
        B b=null;
        if(args.length>0){
            b=new B();
            b.v=args.length;
        }
        if(b!=null&&b.v>1){
            System.out.println("MARK1");
        }
        if(b==null||b.v==1){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
