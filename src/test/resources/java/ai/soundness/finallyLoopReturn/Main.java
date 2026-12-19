public class Main {
    static int n;
    static int f(int k){
        for(int i=0;i<3;i++){
            try{
                if(i==k){
                    return i;
                }
            }finally{
                n++;
            }
        }
        return 9;
    }
    public static void main(String[] args) {
        int r=f(args.length);
        if(r==1&&n==2){
            System.out.println("MARK1");
        }
        if(r==0&&n==1){
            System.out.println("MARK2");
        }
        if(r==9){
            System.out.println("MARK3");
        }
    }
}
