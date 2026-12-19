public class Main {
    static int n;
    static void r(int k){
        if(k>0){
            n=n+1;
            r(k-1);
        }
    }
    public static void main(String[] args) {
        r(3);
        if(n==3){
            System.out.println("MARK1");
        }
        if(n==1){
            System.out.println("MARK2");
        }
    }
}
