public class Main {
    static int n;
    public static void main(String[] args) {
        if(n==0){
            System.out.println("MARK1");
        }
        new Q();
        if(n==7){
            System.out.println("MARK2");
        }
        n=1;
        new Q();
        if(n==1){
            System.out.println("MARK3");
        }
    }
}
class Q{static{
        Main.n=7;
}}
