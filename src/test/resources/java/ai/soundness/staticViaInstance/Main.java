public class Main {
    public static void main(String[] args) {
        C a=new C();
        C b=new C();
        a.n=3;
        if(b.n==3){
            System.out.println("MARK1");
        }
    }
}
class C{static int n;}
