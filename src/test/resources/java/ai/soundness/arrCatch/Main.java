public class Main {
    public static void main(String[] args) {
        int[] a=new int[2];
        int n=0;
        try{
            a[args.length]=1;
            n=1;
            a[args.length+1]=2;
            n=2;
        }catch(ArrayIndexOutOfBoundsException e){
            if(n==0){
                System.out.println("MARK1");
            }
            if(n==1){
                System.out.println("MARK2");
            }
        }
        if(a[1]==2){
            System.out.println("MARK3");
        }
        if(a[0]==0){
            System.out.println("MARK4");
        }
    }
}
