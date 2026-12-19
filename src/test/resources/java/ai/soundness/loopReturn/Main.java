public class Main {
    static int f(int n){
        for(int i=0;i<n;i++){
            if(i==1){
                return 5;
            }
        }
        return 0;
    }
    public static void main(String[] args) {
        int r=f(args.length);
        if(r==5){
            System.out.println("MARK1");
        }
        if(r==0){
            System.out.println("MARK2");
        }
    }
}
