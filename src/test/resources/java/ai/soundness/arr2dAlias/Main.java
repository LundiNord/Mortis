public class Main {
    public static void main(String[] args) {
        int[][] g=new int[2][2];
        int[] r=g[1];
        r[0]=8;
        if(g[1][0]==8){
            System.out.println("MARK1");
        }
    }
}
