public class Main {
    static int n;
    static boolean t(int k){
        n=n*10+k;
        return k>1;
    }
    public static void main(String[] args) {
        boolean r=args.length>0&&(t(1)||t(2))&&t(3);
        if(r){
            System.out.println("MARK1");
        }else{
            System.out.println("MARK2");
        }
        if(n==0){
            System.out.println("MARK3");
        }
        if(n==123){
            System.out.println("MARK4");
        }
    }
}
