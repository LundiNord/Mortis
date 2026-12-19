public class Main {
    public static void main(String[] args) {
        B a=new B();
        B c=new B();
        B b;
        if(args.length>0){
            b=a;
        }else{
            b=c;
        }
        b.v=4;
        if(a.v==4){
            System.out.println("MARK1");
        }
        if(c.v==4){
            System.out.println("MARK2");
        }
        if(a.v==0){
            System.out.println("MARK3");
        }
        if(c.v==0){
            System.out.println("MARK4");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
