public class Main {
    static int n;
    public static void main(String[] args) {
        System.out.println(new Z());
        if(Z.n==1){
            System.out.println("MARK1");
        }
    }
}
class Z{static int n; public String toString(){n++; return "zz";}}
