public class Main {
    public static void main(String[] args) {
        int[] a={1,2};
        int[] b=new int[2];
        System.arraycopy(a,0,b,0,2);
        if(b[1]==2){
            System.out.println("MARK1");
        }
        if(a[0]==1){
            System.out.println("MARK2");
        }
    }
}
