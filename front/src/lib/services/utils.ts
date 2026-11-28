export const formatTime = (time: string | undefined) => {
    if(time === undefined) return ""

    const timeNumber = +time
    const hours = Math.floor((timeNumber / 60) % 60)
    const minutes = Math.floor((timeNumber % 60) % 60)

    if(hours > 0) {
        return `${hours} h ${minutes} min`
    }else {
        return `${minutes} min`
    }
}

