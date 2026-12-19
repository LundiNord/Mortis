public class Main {
    public static void main(String[] args) {
        int[] a=new int[1];
        int[] c=new int[1];
        int[] b=a;
        if(args.length>0){
            b=c;
        }
        b[0]=4;
        if(a[0]==4){
            System.out.println("MARK1");
        }
        if(c[0]==4){
            System.out.println("MARK2");
        }
        if(a[0]==0){
            System.out.println("MARK3");
        }
    }
}
