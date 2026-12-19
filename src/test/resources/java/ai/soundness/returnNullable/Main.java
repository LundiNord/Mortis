public class Main {
    static B mk(int n){
        if(n>0){
            return null;
        }
        return new B();
    }
    public static void main(String[] args) {
        B b=mk(args.length);
        if(b==null){
            System.out.println("MARK1");
        }
        if(b!=null){
            System.out.println("MARK2");
        }
    }
}
class B{int v;}
