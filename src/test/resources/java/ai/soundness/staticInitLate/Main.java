public class Main {
    static int n;
    public static void main(String[] args) {
        n=5;
        if(Q.start==5){
            System.out.println("MARK1");
        }
        n=6;
        if(Q.start==5){
            System.out.println("MARK2");
        }
    }
}
class Q{static int start=Main.n;}
