public class Main {
    static B f;
    public static void main(String[] args) {
        if(args.length>0){
            f=new B();
        }
        if(f==null){
            System.out.println("MARK1");
        }
        if(f!=null){
            System.out.println("MARK2");
        }
    }
}
class B{int v;}
