public class Main {
    public static void main(String[] args) {
        Object o="s";
        if(args.length>0){
            o=new B();
        }
        try{
            B b=(B)o;
            b.v=3;
            System.out.println("MARK1");
        }catch(ClassCastException e){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
