public class Main {
    public static void main(String[] args) {
        int[] c=new int[2];
        int[] d=c;
        java.util.stream.IntStream.range(0,3).forEach(i->c[1]+=i);
        if(d[1]==3){
            System.out.println("MARK1");
        }
    }
}
