public class Main {
    static B mk(int n){
        B b=new B();
        if(n>0){
            b.v=1;
            return b;
        }
        b.v=2;
        return b;
    }
    public static void main(String[] args) {
        B b=mk(args.length);
        if(b.v==1){
            System.out.println("MARK1");
        }
        if(b.v==2){
            System.out.println("MARK2");
        }
    }
}
class B{int v;}
