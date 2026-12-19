public class Main {
    public static void main(String[] args) {
        int i=1;
        int r=i+(i=5)*i;
        if(r==26){
            System.out.println("MARK1");
        }
        int[] a=new int[3];
        int k=0;
        a[k++]=k;
        if(a[0]==1){
            System.out.println("MARK2");
        }
    }
}
