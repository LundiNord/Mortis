public class Main {
    public static void main(String[] args) {
        B b=null; if(args.length>0){b=new B();}
        if(b==null){
            System.out.println("MARK1");
        }
        if(b!=null){
            System.out.println("MARK2");
        }
    }
}
class B{int v;}
