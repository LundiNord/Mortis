public class Main {
    public static void main(String[] args) {
        int[] a=new int[3];
        int i=0;
        while(i<args.length){
            if(a[0]==1){
                System.out.println("MARK1");
            }
            a[0]=1;
            i++;
        }
    }
}
