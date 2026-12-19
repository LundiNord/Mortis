public class Main {
    public static void main(String[] args) {
        C a=new C();
        C b=new C();
        if(C.n==2){
            System.out.println("MARK1");
        }
        if(b.get()==2){
            System.out.println("MARK2");
        }
    }
}
class C{static int n; C(){n++;} int get(){return n;}}
