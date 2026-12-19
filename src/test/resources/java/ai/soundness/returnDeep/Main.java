public class Main {
    static int n;
    static int f(int k){
        if(k>0){
            n=1;
            if(k>1){
                n=2;
                return 5;
            }else{
                n=3;
                return 6;
            }
        }
        n=4;
        return 7;
    }
    public static void main(String[] args) {
        int r=f(args.length);
        if(n==2){
            System.out.println("MARK1");
        }
        if(n==3){
            System.out.println("MARK2");
        }
        if(n==4){
            System.out.println("MARK3");
        }
        if(r==5){
            System.out.println("MARK4");
        }
        if(r==6){
            System.out.println("MARK5");
        }
    }
}
