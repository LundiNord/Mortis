public class Main {
    static int n;
    static int f(int k){
        n=1;
        if(k>0){
            return 7;
        }
        n=2;
        return 8;
    }
    public static void main(String[] args) {
        int r=f(args.length);
        if(r==7){
            System.out.println("MARK1");
        }
        if(n==1){
            System.out.println("MARK2");
        }
    }
}
