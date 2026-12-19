public class Main {
    public static void main(String[] args) {
        B a=new B();
        B b=a;
        b.v=4;
        if(a.v==4){
            System.out.println("MARK1");
        }
    }
}
class B{int v;}
